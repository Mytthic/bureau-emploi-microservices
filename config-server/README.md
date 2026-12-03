# config-server – port 8888

Gives every service its configuration from the `config-repo/` folder (Spring Cloud Config, *native* mode = local files, no separate Git repo).

- Start it **second** (after Eureka). Services and the gateway fail to start without it.
- See what a service receives: http://localhost:8888/candidate-service/default
- Files: `config-repo/application.yml` (shared by everyone: Eureka, RabbitMQ, Keycloak, datasource login, JPA) + `config-repo/<service-name>.yml` (port, database).
- `search-locations` has `../config-repo/` and `./config-repo/`, so it works whether IntelliJ runs it from this folder or from the repo root.

To change a setting of your service: edit `config-repo/<your-service>.yml` and **restart your service** (the Config Server re-reads the files itself). Tell the team before editing `config-repo/application.yml`, it affects everyone.
