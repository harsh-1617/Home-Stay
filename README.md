# CampusNest

CampusNest helps students find rooms and shared homes in one city (Vadodara).
Students browse listings, read verified reviews and send visit or booking
requests. Owners list homes; admins approve owners and listings.

This repository is a learning project. Phase 0 Step 1 is a working skeleton:

- `backend/` — Java 21, Spring Boot 3, Maven (wrapper included), Spring Web + Actuator.
  Exposes `GET /api/config` returning `{ "cityName": "Vadodara", "mockData": true }`
  and `GET /actuator/health`.
- `frontend/` — React + Vite (plain JavaScript and plain CSS), React Router, Axios.
  Calls `/api/config` through the Vite dev proxy and shows the city name and a
  "Demo data" badge on the home page.
- `docker-compose.yml` — local Postgres for later phases (not used by Step 1 yet).

## Prerequisites

- Java 21 or newer (Java 25 works too; the backend compiles for Java 21)
- Node.js 20 or newer
- Docker Desktop (optional for Step 1, needed for Postgres and backend Docker builds)
- No separate Maven install is needed — `backend/mvnw` / `backend/mvnw.cmd` downloads it.
- `JAVA_HOME` must point to your JDK folder (e.g. `C:\Program Files\Java\jdk-25`), not the
  `javapath` shim folder. If `.\mvnw.cmd` says "JAVA_HOME not found", set it for the session:

  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-25"   # use your own JDK path
  ```

## Run locally

### 1. (Optional) Start local Postgres

```powershell
docker compose up -d
```

### 2. Backend (port 8080)

Windows (PowerShell / CMD):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

macOS / Linux:

```bash
cd backend
./mvnw spring-boot:run
```

Check: http://localhost:8080/api/config and http://localhost:8080/actuator/health

### 3. Frontend (port 5173)

Open a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 — you should see "Find your nest in Vadodara" and a
"Demo data" badge. The Vite dev server proxies `/api/*` to `http://localhost:8080`.

## Tests and checks

Backend:

```powershell
cd backend
.\mvnw.cmd test
```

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
