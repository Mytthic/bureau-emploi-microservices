# Kubernetes: job-service with 2 copies

Kubernetes keeps the number of copies that we ask for: it starts them, shares the requests between them,
and replaces a copy that stops. Here only **job-service** runs in Kubernetes. The rest of the project stays in Docker Compose.

```mermaid
flowchart LR
    web["Website"] --> gw["API Gateway"]
    gw -->|"address found in Eureka"| svc
    subgraph k8s["Kubernetes"]
        svc["Service<br/>port 30082"] --> p1["job-service<br/>copy 1"]
        svc --> p2["job-service<br/>copy 2"]
    end
    p1 & p2 --> infra["Docker Compose<br/>PostgreSQL, RabbitMQ, Keycloak,<br/>Config Server, candidate-service"]
```

| File | Role |
|---|---|
| [job-service-config.yaml](job-service-config.yaml) | **ConfigMap**: the addresses of the other tools |
| [job-service-deployment.yaml](job-service-deployment.yaml) | **Deployment**: the image, 2 copies, the memory, the health checks |
| [job-service-service.yaml](job-service-service.yaml) | **Service**: one address for all the copies (load balancing) |

A copy is called a **pod**.

## Prepare (only once)

1. Docker Desktop → **Settings → Kubernetes → Enable Kubernetes** → **kubeadm** → **Apply**. Wait until it is running.
2. Open a new terminal in this folder (`k8s/`):

```bash
kubectl config use-context docker-desktop
kubectl get nodes        # docker-desktop   Ready
kubectl create secret generic bureau-emploi-passwords --from-env-file=../docker/.env
```

The last command copies the passwords of `docker/.env` into Kubernetes, in a **Secret**. They are not in the files of this folder.

## Start

The project must already run with Docker Compose. In `k8s/`:

```bash
kubectl apply -f .
kubectl rollout status deployment/job-service    # wait: "successfully rolled out"
docker stop job-service                          # now only Kubernetes answers
```

Then wait about 30 seconds: Eureka must forget the copy that has just been stopped.

The first time, Kubernetes downloads the image from GitHub: do it before the day of the demo.

## The demo

**1. Orchestration**: 2 copies are running.

```bash
kubectl get pods
```

**2. Load balancing**: start this command, then refresh the job offers on the website several times.
Each request writes one line, which begins with the name of the copy that answers. Both names appear.

```powershell
kubectl logs -f -l app=job-service --prefix --tail=0 | Select-String "job_offers jo1_0"
```

(PowerShell. The filter keeps one line for each request; without it, we see all the SQL.)

`Ctrl + C` stops it. Kubernetes chooses a copy at random for each request, not exactly one after the other.

**3. Fault tolerance**: delete a copy (take a name from `kubectl get pods`).

```bash
kubectl delete pod <name>
kubectl get pods
```

The website still works, and a new copy has already been created.

**4. Scaling**: ask for a third copy.

```bash
kubectl scale deployment job-service --replicas=3
kubectl get pods
```

## Finish: back to Docker Compose only

```bash
docker start job-service         # wait one minute
kubectl delete -f .
```

To free the memory, also turn Kubernetes off in the settings of Docker Desktop.

## If it does not work

| What we see | What to do |
|---|---|
| `ImagePullBackOff` | The image cannot be downloaded: check the internet connection |
| `CreateContainerConfigError` | The Secret is missing: run the command `kubectl create secret...` |
| `READY 0/1` for a long time | `kubectl logs <name>`. Often Docker Compose is not completely started |
| One error on the website just after `docker stop` | Normal: wait 30 seconds and refresh |

After a push on `main`, to use the new image: `docker pull ghcr.io/mytthic/bureau-emploi-job-service:latest`,
then `kubectl rollout restart deployment/job-service`.
