# BookVerse

BookVerse is a full-stack social library platform where users can manage personal books, share them with others, and handle borrowing workflows securely.

## Why this project stands out

- **Full-stack ownership** across backend APIs, frontend experience, and local infrastructure
- **Security-first authentication flow** using JWT + Spring Security
- **Production-style architecture** with layered services, validation, exception handling, and pagination
- **Real user workflows** including registration, account activation, borrowing, returning, and return approval

## Core features

- User registration and email-based account activation
- Secure login and authorization with JWT tokens
- Book CRUD operations (create, update, share, archive)
- Borrowing flow with availability checks
- Book return and owner approval workflow
- Feedback support for shared books

## Tech stack

### Backend
- Java 17
- Spring Boot 3
- Spring Security 6
- Spring Data JPA + PostgreSQL
- Spring Validation (JSR-303)
- JWT (jjwt)
- OpenAPI / Swagger UI

### Frontend
- Angular 18
- TypeScript + RxJS
- Bootstrap 5
- Route guards for authenticated areas
- OpenAPI-generated API client

### Local infrastructure
- Docker Compose
- PostgreSQL
- MailDev (email testing)

## Architecture snapshots

### Class diagram
![Class diagram](screenshots/class-diagram.png)

### Spring Security flow
![Security diagram](screenshots/security.png)

## Run locally

1. **Start infrastructure**
   - `docker compose up -d`
2. **Run backend**
   - `cd BookVerse`
   - `./mvnw spring-boot:run`
3. **Run frontend**
   - `cd BookVerse-ui`
   - `npm install`
   - `npm start`

### Default local URLs
- Frontend: `http://localhost:4200`
- Backend API: `http://localhost:8088/api/v1`
- Swagger UI: `http://localhost:8088/api/v1/swagger-ui/index.html`
- MailDev inbox: `http://localhost:1080`

## What I practiced building

- Secure authentication and authorization for a real workflow
- API-first development with documented endpoints
- Service-layer design with custom exception handling
- End-to-end feature delivery across backend, frontend, and infra