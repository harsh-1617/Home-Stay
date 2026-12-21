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
