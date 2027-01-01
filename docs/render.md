# Restore a Render deployment

Keep the public web service separate from the local demo. Never use the demo profile or its sample accounts on a public service.

1. In the Render workspace, open the backend's failed deploy and search **above** the Hibernate dialect message for the first driver error. Tomcat initializing on port 10000 is expected.
2. Search for the matching Postgres service in all projects and workspaces. Check the database status, region and connection information. A short internal host such as `dpg-…` requires a reachable private network in the same region. The absence of a matching database in one project does not prove deletion.
3. Use the first error to decide what to check.

| First driver error | Check |
| --- | --- |
| UnknownHostException | Database still exists, host matches, backend and database share a region and private network for internal access |
| Connection refused or timeout | Database availability, port, network access rules and route |
| Password authentication failed | Database role and password match the active database |
| Database does not exist | Database name at the end of the JDBC URL |
| SSL error | Provider's TLS requirements and certificate trust |

In the Docker web service's **Environment** settings use the existing Spring variables. Set `SPRING_DATASOURCE_URL` to `jdbc:postgresql://HOST:5432/DATABASE` with provider-required TLS parameters. Use the current database role and password in `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`. The PostgreSQL driver is `org.postgresql.Driver`. Never put credentials in the URL, screenshots or Git. Spring's direct datasource settings override the DB_URL, DB_USERNAME and DB_PASSWORD defaults. Setting a Hibernate dialect cannot restore connectivity.

For a **new, empty** PostgreSQL database use `SPRING_PROFILES_ACTIVE=postgres` and `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`. This enables Flyway. For an existing database, back it up and review the schema and migration history first. Never select create or create-drop for a persistent database. Review and rotate old demo credentials. See the README for JWT signing and first administrator provisioning.

Set `APP_CORS_ALLOWED_ORIGINS` on the backend to the exact static site origin including https, without a trailing slash. Use the URL displayed by Render. Redeploy and verify `/api/health`. On the static site, set `VITE_API_BASE_URL` to the actual backend origin, rebuild and add a rewrite from `/*` to `/index.html` for browser routes. Check sign-in and a dashboard refresh with a synthetic test account.
