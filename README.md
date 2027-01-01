# Hospital appointment API

A Java 17 and Spring Boot portfolio project for patient bookings and doctor schedules. Spring Security verifies signed bearer tokens. Spring Data JPA stores users, doctors and appointments. The optional React client uses the same endpoints as Swagger UI.

![Patient dashboard with available appointment slots](docs/booking.png)

## Run in a browser with GitHub Codespaces

From your chosen branch, select **Code → Codespaces → Create codespace on this branch**. Use the browser editor and wait for the first build. The container installs the tools and starts the demo automatically. In the **Ports** panel, keep **Clinic demo (9095)** private and click its globe icon to open the app. Use the demo accounts below and synthetic data only.

### Edit and preview side by side

1. In the browser editor, use **Ports → Clinic demo → Preview in Editor** if available, or open the forwarded URL in a second browser window. Keep it private. Split the editor to place code and preview side by side.
2. Edit `HealthcareAppFE/src/pages` or `HealthcareAppFE/src/clinic.css` and save. Vite updates the page automatically. Open `/swagger-ui/index.html` on the same forwarded URL to try the API.
3. After editing Java under `src/main/java`, run `bash .devcontainer/build.sh --api-only` in the Codespaces terminal. The backend restarts only after its tests pass. Sign in again after restart. The H2 database is temporary and independent of Render.
4. To work alongside another contributor, choose a separate branch for your edits. Commit and push through Source Control before switching branches. Avoid committing credentials or real patient information.

For an existing Codespace, save your work and run **Codespaces: Rebuild Container** after updating the dev container configuration. To troubleshoot startup, run `tail -f /tmp/clinic-preview.log`. To start manually if the server is stopped, run `bash .devcontainer/start.sh`. Stop the Codespace when finished to conserve compute and delete unused Codespaces to free storage. GitHub quota and billing rules apply.

## Review a change before merging

On GitHub, open **Actions → Verify and release**, select the run for the branch commit and download the **clinic-review** artifact. It contains six browser screenshots from a disposable database. The test checks that the doctor's hours control the available times and the patient sees the completed visit after signing back in.

To try the same flow interactively, run the local demo below. To use a different API port, pass `--server.port=9090` when launching the jar and run `CLINIC_API_URL=http://127.0.0.1:9090 npm run dev` in HealthcareAppFE.

## Run the whole demo with Java 17 or newer

Download **clinic-preview** from the branch's successful GitHub Actions run. Extract the ZIP into a new folder, open a terminal there and run:

```sh
java -jar clinic-preview.jar
```

Wait for startup and open http://127.0.0.1:9095 in your browser. The React client, API and demo database run in one process. Use the accounts below and synthetic data only. Stop with Ctrl+C. Restarting clears the data.

To build the same file from source, run `(cd HealthcareAppFE && npm ci && npm run build)` with VITE_API_BASE_URL unset, then `./mvnw -Ppreview clean verify`. Find the file under `target/`. The regular Maven build remains API-only.

## Portfolio walkthrough

1. Sign in as an administrator and add a doctor. Change the daily schedule to 10:00–16:00.
2. Register a patient, choose the doctor and a future day, then reserve a time.
3. Sign in as the doctor and complete the visit. The patient can see the result on their next dashboard load.

```mermaid
flowchart LR
    Client[React or Swagger] --> Security[Spring Security + JWT]
    Security --> API[Role-checked controllers]
    API --> Service[Appointment transactions]
    Service --> JPA[Spring Data JPA]
    JPA --> DB[(PostgreSQL)]
    Flyway --> DB
```

## Run a local demo

Use a JDK 17 installation. From the repository root, run the following commands. Windows users can use `mvnw.cmd` in place of `./mvnw`.

```sh
./mvnw clean package
java -jar target/healthcare-system-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

Check `GET http://localhost:8081/api/health` and open [Swagger UI](http://localhost:8081/swagger-ui/index.html). The [OpenAPI document](http://localhost:8081/v3/api-docs) lists the request and response schemas.

The **demo** profile uses an in-memory H2 database. Restarting clears demo data. It binds to the loopback interface. Keep it local and use synthetic data only.

| Account | Email | Demo password |
| --- | --- | --- |
| Administrator | admin@test.com | demo-admin-2026 |
| Patient | kabir@test.com | secret1234 |
| Cardiologist | dr.sharma@test.com | doctor123 |
| Dermatologist | dr.mehta@test.com | doctor123 |
| Neurologist | dr.iyer@test.com | doctor123 |

### Optional browser client

Use Node.js 22.12+ or 24. In another terminal, run the following from the repository root.

```sh
cd HealthcareAppFE
npm ci
npm run dev
```

Open the address printed by Vite, normally http://localhost:5173. Vite forwards `/api` to port 8081. For separate hosting, set `VITE_API_BASE_URL` to the backend origin before building, set `APP_CORS_ALLOWED_ORIGINS` on the backend to the exact frontend origin, and configure the static host to serve index.html for client routes. Otherwise the production build expects a same-origin API. The optional `VITE_API_TIMEOUT_MS` defaults to 15000.

## Try the API in Swagger UI

1. Call `POST /api/auth/login` with the patient email and password above. Alternatively, register with a name, email and password of at least six characters. Registration always creates a CITIZEN.
2. Copy the returned token into **Authorize** without the Bearer prefix. Call `GET /api/doctors` and note Dr. Sharma’s ID.
3. Get available times with `GET /api/doctors/{id}/slots?date=2035-08-20`. Call `POST /api/appointments` with that ID and a future date in the hospital's local time. Use the same time zone on the server and client. The API uses local timestamps without offsets.

```json
{
  "doctorId": 1,
  "appointmentDate": "2035-08-20T10:30:00"
}
```

4. Check `GET /api/appointments/my`. Repeat the booking to see a 409 conflict. To cancel your own booking, call `PATCH /api/appointments/{id}/cancel`.
5. Log in as the assigned doctor, replace the token in **Authorize**, and call `GET /api/appointments/doctor/my?page=0&size=5`. Use a booked appointment ID with `PATCH /api/appointments/{id}/status` and body `{"status":"COMPLETED"}` or `{"status":"CANCELLED"}`.

### Rules enforced by the backend

- A booking transaction locks the doctor's row before checking availability. Each doctor has one repeating daily shift in clinic time. Visits start on the hour or half hour and last 30 minutes. Pausing availability leaves existing visits intact. PostgreSQL also enforces uniqueness with a partial index. Only cancellation releases a slot.
- Only the assigned doctor or the patient who booked the visit can change it. Patients can only cancel. Changes lock the appointment row so completed and cancelled visits remain final.
- Doctor pages are ordered by appointment time and ID. Page numbers start at zero and page sizes range from 1 to 100.
- Invalid input returns 400, missing or invalid credentials 401, forbidden actions 403, missing resources 404 and duplicate emails or booked slots 409.

## Admin endpoints

![Admin dashboard with doctor schedules](docs/schedules.png)

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/admin/doctors` | See all doctors, including paused schedules |
| POST | `/api/admin/doctors` | Create a login and doctor record in one transaction with name, specialization, email and a 12–72 character password |
| PUT | `/api/admin/doctors/{id}/schedule` | Set daily hours, e.g. `{"startHour":9,"endHour":17,"accepting":true}` |

## Docker Compose with PostgreSQL

Requires Docker Compose v2, JDK 17 and Node.js 22.12+ or 24. Build the application and client on the host. Leave VITE_API_BASE_URL unset for same-origin requests.

```sh
./mvnw clean verify
(cd HealthcareAppFE && npm ci && npm run lint && npm run build)
docker compose up -d --build --wait
```

Before starting Compose, create a private, untracked `.env` in the project root. Set DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL and ADMIN_PASSWORD. Use a unique password of at least 12 characters for the first administrator and a separate database password. Keep the same keys between restarts. Remove the two ADMIN entries after provisioning. Existing passwords are never overwritten.

Open http://localhost:8080 for the client or http://localhost:8080/swagger-ui/index.html for the API. Nginx routes API calls to Spring Boot. Only the loopback web port is exposed. PostgreSQL data survives `docker compose down`. To run the synthetic concurrency check, export ADMIN_EMAIL and ADMIN_PASSWORD in your shell and run `python3 deploy/smoke.py` against a disposable local stack. This creates test records.

## Persistent development database

For hosted services see [Restore a Render deployment](docs/render.md).

Leave the demo profile off. Create a database and set these environment variables before launching the jar.

| Variable | Purpose |
| --- | --- |
| DB_URL | JDBC URL such as `jdbc:postgresql://localhost:5432/healthcare` or `jdbc:mysql://localhost:3306/healthcare_db` |
| DB_USERNAME, DB_PASSWORD | Credentials for the application database |
| JWT_SECRET | Base64-encoded random signing key of at least 32 bytes. Generate once with `openssl rand -base64 32` and store securely. If omitted, restart invalidates tokens. |
| PORT | HTTP port, default 8081 |
| APP_CORS_ALLOWED_ORIGINS | Comma-separated exact origins for browser access |

Use `SPRING_PROFILES_ACTIVE=postgres` for a fresh PostgreSQL schema. Flyway runs versioned migrations and Hibernate validates the result. The default development profile uses Hibernate schema update and leaves Flyway off. Neither profile adds demo users. Provide ADMIN_EMAIL and ADMIN_PASSWORD on first launch to enable administrator onboarding. Public registration always creates patients.

**Upgrading an existing database** — Back it up first. Flyway intentionally refuses unmanaged, nonempty schemas. Rehearse the migration on a copy, reconcile differences and duplicate active slots, and establish a reviewed baseline before enabling the postgres profile. Verify that `appointment.appointment_date` is a timestamp without time zone on PostgreSQL or DATETIME on MySQL. Older date-only records have lost their times and need manual review. Hibernate schema update is enabled for development. Review existing seeded accounts and rotate their known passwords. Reset legacy plaintext passwords through a trusted process. Do not use real patient data in this demo.

## Verification

`./mvnw test` runs Spring Boot integration tests with MockMvc, real JWT authentication and an isolated H2 database. They exercise booking, cancellation, conflicts, ownership, doctor permissions, request validation and browser origins. In HealthcareAppFE, run `npm run lint` and `npm run build`.

## Continuous integration and delivery

GitHub Actions runs Java tests, frontend checks and a Docker Compose smoke test on pull requests and pushes to feature branches (feature/**), master or main. A `v*` tag also uploads the tested API and web images as a downloadable artifact. Extract the archive, run `docker load -i clinic-images.tar.gz`, then use `docker compose -p clinic up -d --no-build --wait` with the matching compose.yaml and private environment file. Deployment to a public host is a separate operator step.

## License

MIT
