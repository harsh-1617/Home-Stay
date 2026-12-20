# CampusNest

CampusNest helps students find rooms and shared homes in one city (Vadodara).
Students browse listings, read verified reviews and send visit or booking
requests. Owners list homes; admins approve owners and listings.

This repository is a learning project. Phase 0 (Steps 1-4) and Phase 1 (Steps 5-6)
are in place:

- `backend/` — Java 21, Spring Boot 3, Maven (wrapper included), Spring Web, Actuator,
  Spring Data JPA, Bean Validation, Flyway, PostgreSQL driver. Exposes:
  - `GET /api/config` → `{ "cityName": "Vadodara", "mockData": true }`
  - `GET /actuator/health`
  - `GET /api/localities`, `GET /api/colleges`, `GET /api/amenities`
  - `GET /api/listings` with `locality`, `minRent`, `maxRent`, `roomType`
    (`PRIVATE`/`SHARED`), `gender` (`ANY`/`MALE_ONLY`/`FEMALE_ONLY`), `sort`
    (`cheapest`/`best_rated`/`newest`), `page` and `size`, using a JPA
    Specification and returning DTO cards plus pagination metadata.
  Flyway creates the core schema from `V1__init.sql`; `MockDataSeeder` (profile
  `seed`) fills demo localities, colleges, owners, properties, rooms, amenities and
  placeholder photos (safe to run twice).
- `frontend/` — React + Vite (plain JavaScript and plain CSS), React Router, Axios.
  Home and `/listings` show the "Demo data" badge when `mockData` is true and let
  students filter/sort/paginate seeded homes through `FilterBar`, `ListingCard`
  and `ListingBrowser`. Calls go through `src/services/*.js`.
- `docker-compose.yml` — local Postgres 16 (`campusnest` / `campusnest`) exposed on
  host port **5433** so it does not clash with a PostgreSQL installed on 5432.

## Prerequisites

- Java 21 or newer (Java 25 works too; the backend compiles for Java 21)
- Node.js 20 or newer
- Docker Desktop (for local Postgres; also used by the Testcontainers backend test)
- No separate Maven install is needed — `backend/mvnw` / `backend/mvnw.cmd` downloads it.
- `JAVA_HOME` must point to your JDK folder (e.g. `C:\Program Files\Java\jdk-25`), not the
  `javapath` shim folder. If `.\mvnw.cmd` says "JAVA_HOME not found", set it for the session:

  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-25"   # use your own JDK path
  ```

## Run locally

### 1. Start local Postgres (host port 5433)

From the repo root:

```powershell
docker compose up -d
```

### 2. Backend (port 8080)

Run with `dev` (demo password config) + `seed` (demo data). Flyway migrates on
startup and the seeder skips anything that already exists.

Windows (PowerShell):

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev,seed"
```

Windows (CMD):

```bat
cd backend
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev,seed
```

macOS / Linux:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,seed
```

Check the APIs:
http://localhost:8080/api/config, http://localhost:8080/api/localities,
http://localhost:8080/api/listings and http://localhost:8080/actuator/health

Example filtered search:
`http://localhost:8080/api/listings?locality=<localityId>&minRent=5000&maxRent=12000&roomType=PRIVATE&gender=FEMALE_ONLY&sort=cheapest&page=0&size=9`

Demo accounts (password `demo1234`, overridable with `DEMO_PASSWORD`):
`student@demo.com`, `student2@demo.com`, `owner@demo.com`, `owner2@demo.com`,
`owner3@demo.com`, `admin@demo.com`.

### Inspect the database

```powershell
docker exec -it campusnest-postgres psql -U campusnest -d campusnest -c "\dt"
docker exec -it campusnest-postgres psql -U campusnest -d campusnest -c "select version, description, success from flyway_schema_history"
```

### 3. Frontend (port 5173)

Open a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 — you should see "Find your nest in Vadodara", a
"Demo data" badge, the filter bar and 9 homes per page. Filters are sent to
`GET /api/listings`; `/listings` has the same browser. The Vite dev server proxies
`/api/*` to `http://localhost:8080`.

## Tests and checks

Backend:

```powershell
cd backend
.\mvnw.cmd test
```

The backend tests include a Testcontainers test that starts a throwaway Postgres,
applies Flyway and runs the seeder three times to prove idempotency, plus
`ListingService` filter/sort/pagination tests and `ListingController` DTO and
validation tests. They need Docker running.

Frontend:

```powershell
cd frontend
npm test
npm run lint
npm run build
```

## Backend Docker image

```powershell
cd backend
docker build -t campusnest-backend .
docker run -p 8080:8080 campusnest-backend
```

## Deploy notes

- Vercel: root directory `frontend/`. `frontend/vercel.json` rewrites `/api/*` to the
  Render backend. Replace `<app>` with your Render app name before deploying.
- Render: root directory `backend/`, Docker, health check `/actuator/health`.
- Never commit `.env` files. Secrets go in the Render/Vercel dashboards.
