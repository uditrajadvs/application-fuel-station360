# FuelStation360 backend

Requires JDK 21. The Maven Wrapper supplies the project Maven version.

Run `.\mvnw.cmd spring-boot:run` on Windows for the local API at `http://127.0.0.1:8080`. Its `GET /api/v1/status` endpoint reports the API state and whether a database is connected. Responses use JSON. An unavailable configured database returns HTTP 503 with a Problem Details response.

For PostgreSQL, provide `FUEL360_DB_PASSWORD` securely in your local environment or IDE run configuration. Set the Spring profile to `postgres`, then run the application. The profile defaults to the local `fuel_station360_db` database and `fuel_station360_app` role. Override those defaults with `FUEL360_DB_URL` and `FUEL360_DB_USER` when needed.

The PostgreSQL check runs a read-only query through MyBatis. Flyway is configured as a dependency and disabled until the first schema migration is approved.
