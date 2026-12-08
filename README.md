# Local Service Booking

Native Android marketplace for finding and booking local services. The Android client uses Kotlin and Jetpack Compose; the REST API uses Spring Boot 3 and Java 21; PostgreSQL runs in Docker and Flyway creates and seeds the schema.

## What is included

- Customer, provider, and admin accounts with BCrypt passwords and JWT sessions.
- Provider and service search, category filters, ratings, reviews, and booking history.
- Booking approval, rejection, cancellation, completion, overlap checks, and status history.
- Provider profile and service management; admin user/category management and reports.
- Room cache for recently loaded services and bookings, DataStore session storage, and Compose light/dark themes.
- PostgreSQL migrations and starter data for Plumbing, Electrical, Cleaning, Tutoring, Painting, and Carpentry.

## Run on Windows

You need Java 21, Maven, Docker Desktop, and Android Studio. Docker Desktop must be running before starting the database.

1. Copy `.env.example` to `.env` in the repository root. Set the same private password for `POSTGRES_PASSWORD` and `DATABASE_PASSWORD`. Replace `JWT_SECRET` with a private random value of at least 32 characters. Keep `.env` on your computer; Git ignores it.
2. In a terminal at the repository root, start PostgreSQL:

   ```powershell
   docker compose up -d
   ```

   The default host port is `5433` so it can run beside a PostgreSQL installation already using `5432`. Change `POSTGRES_PORT` and the port in `DATABASE_URL` together if needed.

3. In another terminal at the repository root, start the backend:

   ```powershell
   .\scripts\run-backend.ps1
   ```

   Flyway applies migrations and demo data on first start. Keep this terminal open while using the app. Stop the backend with **Ctrl+C**.

4. Open the `android-app` folder in Android Studio, wait for Gradle sync, select the `app` run configuration, choose an emulator, and press **Run**. The default emulator API address is `http://10.0.2.2:8080/`.

   To change the address, add `API_BASE_URL=http://10.0.2.2:8080/` to `android-app/local.properties`. For a physical phone, use the computer's LAN address, for example `http://192.168.1.20:8080/`; add that exact IP as a development domain in `android-app/app/src/main/res/xml/network_security_config.xml` and allow port `8080` through Windows Firewall.

5. Open the API documentation at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html). Health check: [http://localhost:8080/api/health](http://localhost:8080/api/health).

To stop PostgreSQL while preserving its data, run `docker compose stop`. Start it again with `docker compose start`. `docker compose down` also preserves the database volume; do not add `-v` if you want to keep your local bookings and accounts.

## Demo accounts

The seeded accounts share the development password `DevPass123`:

| Role | Username | Email |
| --- | --- | --- |
| Admin | `admin` | `admin@local.test` |
| Provider | `provider1` through `provider6` | `provider1@local.test` through `provider6@local.test` |
| Customer | `customer1` through `customer3` | `customer1@local.test` through `customer3@local.test` |

New accounts can use any non-empty password of up to 72 UTF-8 bytes while this project is in development. This matches BCrypt's input limit and still accepts simple development passwords such as `0000`. Use non-production credentials and a private local JWT secret.

## Main API routes

All routes use the `/api` prefix. Register and login are public; other application routes require a bearer token.

| Feature | Routes |
| --- | --- |
| Auth | `POST /auth/register`, `POST /auth/login`, `POST /auth/logout`, `GET/PUT /auth/me` |
| Browse | `GET /categories`, `GET /services`, `GET /providers`, `GET /providers/{id}`, `GET /providers/{id}/reviews` |
| Provider | `GET/PUT /provider/profile`, `POST /provider/services`, `PUT/DELETE /provider/services/{id}`, `GET /provider/dashboard` |
| Bookings | `POST /bookings`, `GET /bookings`, `GET /bookings/{id}`, `PATCH /bookings/{id}/status`, `POST /bookings/{id}/review` |
| Admin | `GET /admin/users`, user create/update, category create/update/deactivate, `GET /admin/dashboard` |

Requests and responses are JSON. Search accepts `q`, `categoryId`, `page`, and `size` on `/services`; provider search accepts `search`, `categoryId`, `page`, `size`, and `sort` on `/providers`. Customers see their own bookings, providers see bookings for their services, and admins can see all bookings.

## Verify the project

From the repository root:

```powershell
mvn test
```

From `android-app`:

```powershell
.\gradlew.bat assembleDebug
```

Backend tests use an isolated in-memory database and do not alter the Docker database. The Android APK is written to `android-app/app/build/outputs/apk/debug/app-debug.apk`.

## Database changes

Flyway migrations are in `src/main/resources/db/migration`. The project uses the PostgreSQL volume named by Docker Compose; starting the app adds new migrations without dropping existing local records. Current Compose image is PostgreSQL 17 to preserve the database volume created by this project. No XAMPP or PHP is used.
