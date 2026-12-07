# Local Service Booking App

Backend starter for **Title 2: Local Service Booking App** (Androide Project).

## Stack

- Java 21 and Spring Boot
- PostgreSQL, started with Docker Compose
- Spring Data JPA and Bean Validation
- No PHP, MySQL, or XAMPP

## Start the database

```powershell
docker compose up -d postgres
```

The development database is available at `localhost:5432` with database `local_service_booking`. Set `POSTGRES_PASSWORD`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` before deployment; the defaults are for local development only.

## Run the API

Install Java 21 and Maven, then run:

```powershell
mvn spring-boot:run
```

The starter health endpoint is `GET http://localhost:8080/api/health`.

## Core project scope

The supplied project brief identifies these required modules:

- Authentication and roles: Admin, Service Provider, Customer
- User management and role assignment
- Service category CRUD
- Provider profile and service listings
- Customer browsing and provider details
- Booking creation, provider decisions, completion, and status history
- Booking history and status filters
- Reviews and provider ratings
- Provider search and booking filters
- Admin dashboard and reports
- Role-based access control

Suggested extras in the brief include in-app payments, real-time chat, maps/location, push notifications, provider verification, and subscriptions/commission billing. These are stretch features and are not implemented in this starter.

## Requirements note

The starter uses only the module page provided in the conversation image. Review the general requirements pages before fixing any additional frontend, deployment, or documentation choices.
 and check our group projects

Group: bugfarmers404
