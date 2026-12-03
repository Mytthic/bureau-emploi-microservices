# discovery-server (Eureka) – port 8761

The "phone book" of the platform: every service registers here with its name, and the gateway / OpenFeign find services by name (`lb://job-service`) instead of a hard-coded URL.

- Dashboard: http://localhost:8761
- Start it **first** (after Docker). Run `DiscoveryServerApplication` in IntelliJ, or `.\mvnw.cmd spring-boot:run` in this folder.
- Config: `src/main/resources/application.yml` (`register-with-eureka: false`, `fetch-registry: false`: the server doesn't register itself; self-preservation off for dev).
- You normally never change this service.

A service appears ~30 s after it starts. A stopped service disappears after ~1–2 min.
