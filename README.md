# Local Service Booking App

Native Android client and Spring Boot REST API for Title 2 of the Androide Project.

**Group: bugfarmers404**

## Technology

- Android: Kotlin, Jetpack Compose, MVVM, Retrofit/OkHttp, coroutines, DataStore; min SDK 24 and stable API 36 target.
- Backend: Java 21, Spring Boot, JDBC, Flyway migrations, BCrypt password hashing.
- Database: PostgreSQL 17 in Docker Compose. XAMPP, PHP, and MySQL are not used.

## Run the backend

Start Docker Desktop, then from this repository root:

```powershell
docker compose up -d postgres
$env:APP_SEED_PASSWORD='ChooseYourOwnLocalPassword'
mvn spring-boot:run
```

The API is at `http://localhost:8080`; check `http://localhost:8080/api/health`. If Windows already uses port 5432, set `$env:POSTGRES_PORT='5433'` before starting Compose and set `$env:DATABASE_URL='jdbc:postgresql://localhost:5433/local_service_booking'` before running Maven.

The first start runs the versioned SQL migration. Setting the seed password creates demo accounts and a sample service for all three roles; use at least 8 characters. The local value exists only in your shell session.

Demo sign-ins use the password you chose:

| Role | Email |
| --- | --- |
| Admin | `admin@local.test` |
| Provider | `provider@local.test` |
| Customer | `customer@local.test` |

New registrations receive the Customer role. Change demo credentials before any deployment.

## Run the Android app

1. In Android Studio, choose **Open** and select this repository's `android-app` folder.
2. Let Gradle sync and install Android SDK Platform 36 if Studio prompts.
3. Start an Android emulator, start the backend above, then press **Run** for the `app` configuration.

The emulator connects to the host backend at `10.0.2.2:8080`. For a physical phone, set `API_BASE_URL=http://YOUR_COMPUTER_LAN_IP:8080/` in `android-app/local.properties` and allow that port through Windows Firewall. Use HTTPS for any non-local deployment. The API base URL is a build setting and isn't committed.

## Included workflows

- Customer: account registration and login, service search/category filter, booking requests, booking history, and reviews after completion.
- Provider: service CRUD, profile/availability, incoming bookings, accept/decline, and mark accepted bookings complete.
- Admin: account creation/deactivation and role assignment, category CRUD, booking overview, category counts, and top-rated providers.
- Sessions persist on-device with DataStore; logout removes the saved session. APIs check role and record ownership server-side.

Flyway schema and SQL category seeds are in `src/main/resources/db/migration`. PostgreSQL stores users, categories, provider profiles, services, bookings, status history, reviews, and sessions with foreign keys and constraints.
