# Home Stay: Agent Handoff

Single source of truth for the coding agent. Read fully before writing code.

## 1. What we are building

Web app for students living away from home. Students browse rooms and shared homes in **one city**, see photos, compare, read verified reviews, and send visit/booking requests. Owners list homes. Admin approves owners and listings. Later phases add Redis (rate limits and cache), token payments, and an AI assistant.

- Learning + portfolio project, **not for real users**. Small, finished, deployed, tested beats big and half-built.
- The developer is **learning React and Spring Boot**. Keep code simple and readable, and explain each new concept in 2-3 lines in your reply.
- Monthly rent is paid directly between student and owner. In-app payment (Phase 8) is only a small booking token in Dodo **test mode** (it stays in test mode).

## 2. Hard constraints (never violate)

| Area | Rule |
|---|---|
| Frontend | React + **JavaScript** (Vite). No TypeScript, no Next.js, no Tailwind, no UI framework. **Plain CSS only.** |
| Backend | Java 21 + Spring Boot 3 + Maven. REST/JSON only. |
| Hosting | Vercel (frontend), Render (backend, Docker), Supabase (Postgres + Storage), Upstash (Redis, Phase 7). |
| Scope | One city (`CITY_NAME` config). **JWT, Redis, payments and AI are in scope**, each built in its own phase (section 12). Not planned: chat, Google login, PostGIS, multi-city (see "Later"). |
| Phase discipline | Do not build, stub or add tables/config for a feature before its phase. |
| Libraries | Only those in section 3. Ask before adding any other. No SDKs for Dodo or Gemini (use Spring `RestClient`). |
| Extras | No interface or abstraction "for later". Add an interface only when a second implementation exists. |
| Shortcuts | Mark with comment: `shortcut: <limit>, <when to upgrade>`. |

## 3. Stack

**Frontend:** React, Vite, React Router, Axios, react-leaflet + OpenStreetMap (map is optional, Phase 1b), Vitest + React Testing Library, ESLint, Prettier.

**Backend (from the start):** Spring Web, Spring Security (stateless JWT), jjwt, Spring Data JPA, Bean Validation, Spring Mail, Actuator, Flyway, PostgreSQL driver, springdoc-openapi, JUnit 5, Mockito, Testcontainers.
**Added in Phase 7:** Spring Data Redis (Lettuce).
Phases 8 and 9 need no new library (Dodo and Gemini are called with `RestClient`; pgvector is used through plain SQL/JdbcTemplate).

**Services:** Supabase Postgres + Storage (+ pgvector extension in Phase 9), Upstash Redis (Phase 7), Dodo Payments test mode (Phase 8), Google Gemini API free tier (Phase 9), Brevo or Resend SMTP (not Gmail), GitHub Actions.

## 4. Architecture rules

**Backend layering. Never skip a layer.**

```
Controller -> Service -> Repository (JPA) -> DB
                 \-> StorageService, EmailService, (later) RedisRateLimiter, PaymentService, AiService
```

- Controllers: take DTOs with `@Valid`, return DTOs. No logic. Never return entities.
- Services: all rules (roles, ownership, availability, ratings, prices).
- External APIs (Supabase Storage, Dodo, Gemini) are each wrapped by one service class.

**Frontend:** components never call Axios directly. They call `src/services/*.js`, which use one Axios instance in `src/api/client.js`.

**Same-origin API:** the browser only talks to the Vercel domain. `frontend/vercel.json`:

```json
{ "rewrites": [{ "source": "/api/:path*", "destination": "https://<app>.onrender.com/api/:path*" }] }
```

Local dev: Vite proxy `/api` -> `http://localhost:8080`. This keeps the refresh-token cookie first-party and avoids CORS.

**Time and money:** money in INR (`numeric` / `BigDecimal`). Times stored UTC (`Instant`), shown in IST in the frontend.

## 5. Repo layout

```
homestay/
  .github/workflows/ci.yml
  docker-compose.yml                 # local Postgres (+ Redis from Phase 7)
  frontend/
    index.html, vite.config.js, vercel.json, package.json
    src/
      main.jsx, App.jsx
      api/client.js                  # Axios + Bearer token + refresh-on-401
      services/   authService, listingService, requestService, reviewService, favoriteService, ownerService
                  (Phase 8) paymentService   (Phase 9) aiService
      context/AuthContext.jsx
      pages/      Home, Listings, ListingDetail, Login, Signup, Saved, MyRequests, Profile, NotFound
                  owner/{Dashboard, ListingForm, Requests}
                  admin/{Approvals, Reports}
                  (Phase 8) PaymentResult
      components/ ListingCard, PhotoGallery, FilterBar, RatingStars, ReviewList, RequestForm,
                  Navbar, Footer, Loader, ErrorMessage, ProtectedRoute
                  (Phase 9) ChatWidget
      styles/     global.css, variables.css
      utils/formatters.js             # INR, IST dates
    tests/
  backend/
    pom.xml, Dockerfile
    src/main/java/com/homestay/
      HomeStayApplication.java
      config/     SecurityConfig, FeatureFlags, OpenApiConfig   (Phase 7) RedisConfig
      security/   JwtService, JwtAuthFilter
      controller/ Auth, Listing, Property, Photo, Request, Review, Favorite, Report, Admin, Config
                  (Phase 8) Payment, DodoWebhook   (Phase 9) Ai
      service/    Auth, RefreshToken, Listing, Property, Photo, Request, Review, Favorite, Email, Storage
                  (Phase 7) RateLimiter   (Phase 8) Payment   (Phase 9) Ai, Embedding
      repository/ one per entity
      entity/     User, RefreshToken, Locality, College, Property, Room, Amenity, Photo, BookingRequest, Review, Favorite, Report
                  (Phase 8) Payment   (Phase 9) AiDocument
      dto/
      scheduler/  RoomFreshnessJob
      exception/  GlobalExceptionHandler
      seed/       MockDataSeeder
                  (Phase 9) EmbeddingJob
    src/main/resources/ application.yml, application-dev.yml, application-prod.yml, db/migration/V*.sql
    src/test/java/
```

## 6. Database (Postgres, Flyway only)

Every change is a new migration `V<n>__name.sql`. Never edit an applied one. Keep migrations backward compatible (add first, remove later).

### Core tables (Phase 0)

| Table | Columns |
|---|---|
| `users` | id uuid pk, email unique, password_hash (BCrypt), role (STUDENT/OWNER/ADMIN), full_name, phone, college_name null, owner_verified bool default false, verification_doc_path null, created_at |
| `localities` | id, name, lat, lng |
| `colleges` | id, name, lat, lng |
| `properties` | id, owner_id fk, locality_id fk, title, description, address_line, lat, lng, property_type (FLAT/HOUSE/PG/HOSTEL), gender_policy (ANY/MALE_ONLY/FEMALE_ONLY), rules, status (DRAFT/PENDING/PUBLISHED/PAUSED), avg_rating numeric default 0, review_count int default 0, created_at, updated_at |
| `rooms` | id, property_id fk, name, room_type (PRIVATE/SHARED), beds_total, beds_available, monthly_rent, deposit, furnished, attached_bath, ac, available_from date, min_stay_months default 6, last_confirmed_at timestamptz, version bigint (`@Version`) |
| `amenities` | id, code, label |
| `property_amenities` | property_id, amenity_id (composite pk) |
| `photos` | id, property_id fk, storage_path, thumb_path, caption, sort_order, is_cover, created_at |
| `booking_requests` | id, student_id fk, room_id fk, type (VISIT/BOOKING), status (PENDING/ACCEPTED/DECLINED/CANCELLED/EXPIRED), move_in_date, duration_months, message, created_at, updated_at, responded_at null. **Partial unique index** on (student_id, room_id) where status = 'PENDING' |
| `reviews` | id, property_id fk, student_id fk, booking_request_id fk, rating_overall (1-5), rating_cleanliness, rating_safety, rating_value (each 1-5), title, body, owner_reply null, replied_at null, status (VISIBLE/HIDDEN), created_at. unique (property_id, student_id) |
| `favorites` | student_id, property_id (composite pk), created_at |
| `reports` | id, reporter_id, property_id null, review_id null, reason, status (OPEN/RESOLVED), created_at |
| `email_logs` | id, to_email, type, status, error, sent_at |

### Added by later phases (new migrations at that phase only)

| Phase | Change |
|---|---|
| 2 | `refresh_tokens`: id uuid pk, user_id fk, token_hash, expires_at, revoked bool, created_at |
| 8 | `payments`: id, booking_request_id fk, provider (`dodo`), provider_payment_id **unique**, amount numeric, currency default INR, status (PENDING/SUCCEEDED/FAILED/REFUND_NEEDED), raw jsonb, created_at. Add `CONFIRMED` to `booking_requests.status` |
| 9 | `create extension vector`; `ai_documents`: id, source_type (PROPERTY/FAQ/POLICY), source_id, content text, embedding vector(768), updated_at; HNSW index on embedding |

**Indexes (Phase 0):** properties(status, locality_id), rooms(property_id, monthly_rent), booking_requests(student_id), booking_requests(room_id, status), reviews(property_id), photos(property_id, sort_order).

## 7. API contract

Propose any change before deviating. All under `/api`. Errors use one JSON shape from `GlobalExceptionHandler`: `{ "status", "message", "fieldErrors"? }`.

| Method + path | Role | Purpose |
|---|---|---|
| GET `/config` | public | `{ cityName, mockData, features }` |
| POST `/auth/signup` | public | role STUDENT or OWNER only |
| POST `/auth/login` | public | returns access token JSON, sets refresh cookie |
| POST `/auth/refresh` | cookie | rotates refresh token, returns new access token |
| POST `/auth/logout` | any | revokes refresh token, clears cookie |
| GET `/auth/me` | any | current user or 401 |
| GET `/localities`, `/colleges`, `/amenities` | public | reference data |
| GET `/listings` | public | search (section 8) |
| GET `/listings/{id}` | public | detail: rooms, photos, amenities, reviews summary |
| GET `/listings/{id}/reviews` | public | paged VISIBLE reviews |
| POST `/favorites/{propertyId}`, DELETE same | STUDENT | save / unsave |
| GET `/favorites` | STUDENT | my saved |
| POST `/requests` | STUDENT | create request |
| GET `/requests/mine` | STUDENT | my requests |
| PATCH `/requests/{id}` | OWNER / STUDENT | accept, decline (owner); cancel (student) |
| GET `/owner/requests` | OWNER | inbox |
| POST `/reviews` | STUDENT | needs an ACCEPTED (or CONFIRMED) request for that property |
| PATCH `/reviews/{id}` | STUDENT | edit within 7 days |
| POST `/reviews/{id}/reply` | OWNER | one reply only |
| POST `/reports` | any logged in | report property or review |
| POST `/properties` | OWNER | create draft |
| PATCH `/properties/{id}` | OWNER | edit, submit (DRAFT -> PENDING), pause |
| POST / PATCH `/properties/{id}/rooms` | OWNER | rooms |
| POST `/rooms/{id}/confirm` | OWNER | "still available" (sets last_confirmed_at) |
| POST `/properties/{id}/photos` | OWNER | multipart upload |
| PATCH `/properties/{id}/photos/order` | OWNER | reorder, set cover |
| POST `/owner/verification` | OWNER | upload ID / ownership proof |
| GET `/admin/approvals` | ADMIN | pending owners + properties |
| PATCH `/admin/owners/{id}`, `/admin/properties/{id}` | ADMIN | approve / reject |
| GET `/admin/reports`, PATCH `/admin/reports/{id}`, PATCH `/admin/reviews/{id}` | ADMIN | moderation, hide review |
| POST `/payments/checkout` | STUDENT | **Phase 8.** body `{ requestId }`, returns `{ checkoutUrl }` |
| POST `/webhooks/dodo` | public (signature) | **Phase 8.** payment result, the only source of truth |
| POST `/ai/chat` | logged in | **Phase 9.** `{ message }` -> `{ answer, listings[] }` |

## 8. Behaviour specs

### Production Security Hardening

- **Passwords & emails:** Enforce `@Size(min = 8)` on signup passwords. Normalize all emails with `trim().toLowerCase(Locale.ROOT)` before uniqueness checks, registration, and login.
- **Refresh token reuse detection:** If an already-revoked refresh token is presented to `/auth/refresh`, immediately revoke all active refresh tokens for that `user_id` and return `401`. Periodically delete expired rows from `refresh_tokens`.
- **Cookie / CSRF defense-in-depth:** Keep `Secure=true` strictly enforced in `prod`. On `/auth/refresh` and `/auth/logout`, validate that the `Origin` (or `Referer`) header matches `FRONTEND_URL` in addition to `SameSite=Strict; Path=/api/auth`.
- **File upload validation (Phase 3):** Verify actual file contents (e.g., `ImageIO.read` / magic bytes), never rely solely on file extensions or client `Content-Type`. Store uploaded objects under random UUID filenames (never original client filenames). Apply the same checks to `/owner/verification` documents and store them in a **private** Supabase bucket.
- **Security headers & Swagger in `prod`:** Keep Spring Security default headers active (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, HSTS). Set `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false` in `application-prod.yml`.
- **Actuator & error hygiene in `prod`:** Expose only `health` (`management.endpoints.web.exposure.include=health`) with `show-details=never`. Keep `server.error.include-stacktrace=never` and return only the uniform JSON error shape from `GlobalExceptionHandler`.
- **Production cutover checklist (for real users):** Run `SPRING_PROFILES_ACTIVE=prod` (without `seed`), set `APP_MOCK_DATA=false`, configure a random `JWT_SECRET` (32+ chars), remove demo accounts/data, and create the real admin account with a strong password (never `admin@demo.com`).

### Auth (JWT, Phase 2)
- BCrypt passwords. ADMIN is created only by seed/DB.
- **Access token:** JWT (HS256, `JWT_SECRET` at least 32 chars), 15 min, claims `sub` = userId and `role`. Returned in JSON. The frontend keeps it **in memory only** (never localStorage) and sends `Authorization: Bearer`.
- **Refresh token:** random string, 7 days, stored **hashed** in `refresh_tokens`, sent as cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/auth`. Rotated on every refresh; old one revoked.
- Spring Security is **stateless**. CSRF is off (bearer auth). `shortcut: SameSite=Strict + path-scoped cookie instead of CSRF tokens for /auth/refresh`.
- Frontend: `AuthContext` calls `/auth/refresh` on page load to restore login. The Axios interceptor adds the header and on a 401 refreshes once, then retries.
- `@PreAuthorize("hasRole('OWNER')")` etc. Ownership checked in services.
- Guest hits a protected action -> login -> return to the same page.

### Search `GET /listings`
Params: `locality, college, minRent, maxRent, roomType, gender, amenities, availableFrom, sort, page, size`. Validate with a query DTO. Use a JPA Specification in `ListingService.search()`. Only PUBLISHED properties with at least one room. Distance to the chosen college uses a lat/lng formula. Returns a page of cards: cover thumbnail, title, locality, rent-from, rating, review count, beds left. Sort: cheapest, best rated, nearest, newest. Keep `search()` as the single entry point (the AI assistant reuses it).

### Owner and listing
1. Owner uploads proof once. Admin sets `owner_verified`. Properties stay PENDING until then.
2. Draft saved at every wizard step. Submit -> PENDING -> admin approves -> PUBLISHED.
3. **Photos:** multipart. Check ownership, type (JPG/PNG/WebP), size (max 5 MB), count (max 10). Process one image at a time (Render free has 512 MB). Resize to max 1600 px plus 400 px thumbnail via ImageIO (this also strips EXIF/GPS). Upload both to Supabase Storage.
4. **Freshness:** owner re-confirms every 14 days. `RoomFreshnessJob` pauses rooms not confirmed for 21 days and emails the owner.

### Requests (Phases 0-6, no payment)
- Create: validate room, dates, `beds_available > 0`. Insert PENDING. The partial unique index blocks duplicates (map the violation to a clean 409). Email the owner.
- Accept: reveal contact details to both sides. For BOOKING, in one transaction:
  `UPDATE rooms SET beds_available = beds_available - 1 WHERE id = ? AND beds_available > 0`. If 0 rows updated, return "room is full". No double booking.
- Expiry: PENDING older than 72 h becomes EXPIRED. Do it lazily on read **and** with `@Scheduled` (Render free can sleep).
- Owner phone/email are returned **only** after ACCEPTED.

### Reviews
- Only after an ACCEPTED (or CONFIRMED) request for that property. Show a "Verified request" label.
- One per student per property; editable 7 days. Owner replies once, cannot delete.
- `avg_rating` and `review_count` recalculated in the same `@Transactional` method that saves the review.
- Anyone logged in can report; admin can hide.

### Emails
Spring Mail, `@Async`, logged in `email_logs`, one retry. Initially: new request (owner), accepted/declined (student), listing approved/rejected (owner), room paused (owner). Phase 8 adds: payment receipt (student), booking confirmed (owner). Each links to the app page.

### Redis (Phase 7)
Upstash via `rediss://` URL and Spring Data Redis.
- **Rate limits** (fixed window, `INCR` + `EXPIRE`) in `RateLimiter`, returns 429: login 5/min per IP+email, search 60/min per IP, request creation 10/min per user, AI chat 10/min per user (when Phase 9 lands).
- **Search cache:** key `listings:{hash of params}`, TTL 60 s. `shortcut: TTL only, no invalidation on edits`.
- **Request lock:** `SET lock:request:{studentId}:{roomId} 1 NX EX 10` before insert, on top of the DB unique index.
- If Redis is unreachable: log a warning and continue without cache or limits (fail open). The app must never go down because of Redis.

### Payments (Phase 8, Dodo test mode)
Applies only to `type = BOOKING` after the owner accepts, behind `features.payments`.
1. `POST /payments/checkout {requestId}`: check the request belongs to the student and is ACCEPTED. **Server computes** `token = monthly_rent * TOKEN_PERCENT / 100`. Create a Dodo checkout session (amount + `requestId` in metadata; check the current Dodo docs for how to create a dynamic-amount one-off payment). Save a `payments` row PENDING. Return `checkoutUrl`.
2. Student pays on Dodo, returns to `/payment/result`, which **polls** `GET /requests/mine` until the status changes. The redirect is never trusted.
3. `POST /webhooks/dodo`: verify the signature with `DODO_WEBHOOK_SECRET` (check Dodo docs for the exact header names and scheme). Reject if invalid. **Idempotent:** skip when `provider_payment_id` already processed. On success, in one transaction: run the guarded bed `UPDATE`, set the request to `CONFIRMED`, set payment SUCCEEDED, store `raw`. If the guarded update changes 0 rows (room filled), set payment `REFUND_NEEDED` and email the student. On failure: payment FAILED.
4. With payments on, **accept no longer decrements beds**; the webhook does.
5. Send the receipt email and notify the owner.
6. Refunds are handled manually in the Dodo test dashboard (`shortcut: no refund API`).
The webhook URL is the public Render URL, `/api/webhooks/dodo`.

### AI assistant (Phase 9, Gemini + RAG)
Behind `features.ai`. Example: "private room under 8000 near my college with wifi, female only".
1. **Embeddings job** (`EmbeddingJob`, run with profile `embed`): build `ai_documents` from property summaries (title, locality, amenities, rules, rent range) and a small FAQ/policy text file. Re-run after seeding. Embeddings come from Gemini (`EMBEDDING_DIM=768`).
2. `POST /ai/chat`: rate limit per user, then call Gemini with **function calling** to extract filters for `search_listings(locality, college, minRent, maxRent, roomType, gender, amenities)`.
3. The server runs the real `ListingService.search()`. **Prices, availability and ratings come only from the database, never from the model.**
4. RAG: embed the question, query `ai_documents` with pgvector (`ORDER BY embedding <=> :q LIMIT 5`) for rules, FAQs and area notes.
5. Send the search results + retrieved docs to Gemini with a strict prompt: compare options, use only the supplied data, say so when there is no data.
6. Return `{ answer, listings[] }`. The frontend `ChatWidget` shows the answer and listing cards that link to `/homes/:id`.
7. **The AI never books, pays, posts or edits.** It only searches, compares, summarizes and links.
8. Optional extras after the chat works: review summaries (from real reviews only) and an owner description helper.

## 9. Mock data (`MockDataSeeder`)

Run: `mvn spring-boot:run -Dspring-boot.run.profiles=dev,seed`

- 1 city (config), 8-10 localities, 5-8 colleges.
- 25-30 properties (flat/house/PG/hostel), 1-3 rooms each, mixed private/shared, believable rent and deposit, some rooms full.
- 4-6 placeholder photos per property, realistic amenity combinations.
- Fake owners and students, 0-10 reviews per property, some owner replies.
- Idempotent, fixed random seed.
- Demo accounts: `student@demo.com`, `owner@demo.com`, `admin@demo.com` (passwords only in dev config).
- When `app.mock-data=true` the frontend shows a small "Demo data" badge.

## 10. Config / env

**Backend (Render env):**

```
CITY_NAME=
FRONTEND_URL=
DB_URL=jdbc:postgresql://<supabase-pooler-host>:5432/postgres
DB_USERNAME=
DB_PASSWORD=
SUPABASE_URL=
SUPABASE_SERVICE_ROLE_KEY=      # backend only, never in frontend
STORAGE_BUCKET=listing-photos
SMTP_HOST=  SMTP_PORT=  SMTP_USER=  SMTP_PASS=  MAIL_FROM=
JWT_SECRET=                     # 32+ random chars
JWT_ACCESS_MINUTES=15
JWT_REFRESH_DAYS=7
APP_MOCK_DATA=true
MAX_PHOTOS_PER_PROPERTY=10
REQUEST_EXPIRY_HOURS=72

# Phase 7
REDIS_URL=rediss://default:<password>@<host>:6379

# Phase 8
FEATURE_PAYMENTS=false
DODO_API_KEY=
DODO_WEBHOOK_SECRET=
DODO_ENV=test
TOKEN_PERCENT=10

# Phase 9
FEATURE_AI=false
GEMINI_API_KEY=
GEMINI_MODEL=
GEMINI_EMBED_MODEL=
EMBEDDING_DIM=768
```

**Frontend:** no secrets and no API URL variable (calls go to `/api`). Never commit `.env` files. Features are read from `GET /config`.

## 11. CI/CD and deploy

**`.github/workflows/ci.yml`** on every PR and push to main:
- `frontend`: `npm ci` -> ESLint -> Vitest -> `vite build`
- `backend`: Java 21 + Maven cache -> `mvn verify` (unit + Testcontainers Postgres, Flyway from scratch; Redis Testcontainer from Phase 7) -> `docker build` (no push)
- Branch protection: merge to main only when both pass.

**Deploy (auto from GitHub):**
- Vercel: root `frontend/`. PR previews, main = production.
- Render: root `backend/`, Docker, health check `/actuator/health`, auto-deploy on main. Flyway migrates on startup.
- Rollback: redeploy previous build on Vercel or Render.

**Environments:** local = docker-compose (Postgres, + Redis from Phase 7) + `vite` + `mvn spring-boot:run`. Production = one Supabase project + one Upstash database. No staging (shortcut: add one before real users, if ever).

**Free-tier realities:**
- Render free sleeps after about 15 min idle (first request is slow). Set up a free pinger (UptimeRobot or GitHub Actions cron) hitting `/actuator/health` every 10 min. It also touches the DB, which keeps Supabase from pausing.
- Supabase direct DB connection is IPv6-only. Render needs the **pooler** connection string (check the dashboard for the current one). If using transaction mode, add `?prepareThreshold=0`.
- Gemini free tier has rate and quota limits, so keep the AI rate limit low.
- Free tier limits change. Recheck before relying on them.

## 12. Build order

Work **one step at a time**. After each step: run tests, then stop and report what was done, how to run it, and what to review. Every step must pass CI and deploy.

| Phase | Step | Done when |
|---|---|---|
| 0 Foundation | 1. Repo with `frontend/` + `backend/` + docker-compose; "hello" endpoint shown in the UI | `npm run dev` and `mvn spring-boot:run` both work locally |
| | 2. CI + Vercel + Render + Supabase connected, rewrite working, pinger set | PR runs CI; deployed UI shows backend response |
| | 3. Flyway V1 schema + reference data | Migrations apply on a clean DB |
| | 4. MockDataSeeder | Seed runs twice without errors or duplicates |
| 1 Browse | 5. Listing endpoints + filters + sort + pagination | Tests cover filters and paging |
| | 6. Home + Listings pages (mobile friendly) | Filters change results |
| | 7. Listing detail: gallery, rooms, amenities | Works for any seeded listing |
| | 8. (optional) Leaflet map + distance to college | Pin and distance shown |
| 2 Accounts (JWT) | 9. JWT access + refresh tokens, signup/login/logout/refresh, `AuthContext`, Axios interceptor, `ProtectedRoute` | Login survives page refresh; refresh rotates; wrong role blocked; expired token refreshes silently |
| | 10. Saved homes, profile | Save/unsave works |
| 3 Owners | 11. Owner dashboard + listing wizard | Draft saved per step |
| | 12. Photo upload (resize, thumbnail, Storage) | Limits enforced; EXIF removed |
| | 13. Admin approvals (owner proof + listings) | Unverified owner cannot publish |
| | 14. Re-confirm availability + freshness job | Stale room gets paused |
| 4 Requests | 15. Request flow + owner inbox + safe bed decrement | Concurrent accepts cannot oversell |
| | 16. Emails | Logged in `email_logs` |
| 5 Trust | 17. Reviews, owner replies, reports, admin hide | Rating updates; non-requesters blocked |
| 6 Launch | 18. Loading/error/empty states, accessibility, page titles, image performance, privacy + terms pages, README with screenshots and architecture diagram | Lighthouse and manual check pass |
| 7 Redis | 19. Upstash + Spring Data Redis, `RateLimiter` (login, search, requests), search cache, request lock, docker-compose Redis | 429 returned over the limit; cache hit visible; app still works with Redis stopped |
| 8 Payments | 20. `payments` migration, `POST /payments/checkout`, Dodo test checkout, `PaymentResult` page | Test checkout opens with the server-computed token |
| | 21. Webhook: signature check, idempotency, guarded bed update, `CONFIRMED`, receipt email, refund-needed path | Replayed webhook changes nothing; invalid signature rejected |
| 9 AI | 22. pgvector migration, `ai_documents`, `EmbeddingJob` | Documents + embeddings created for all properties |
| | 23. `AiService` + `POST /ai/chat` (function calling, search, RAG, strict prompt) + `ChatWidget` | Answers use only DB data; "no data" case handled; rate limited |
| | 24. (optional) Review summaries, owner description helper | Generated only from real data |

**Later (not planned, do not build):** in-app chat, Google login, second city (`cities` table), PostGIS, Playwright e2e, staging environment.

## 13. Definition of done (every step)

- [ ] Code follows layering and constraints above, and nothing from a later phase was added.
- [ ] Input validated with `@Valid`; role and ownership checked on every write.
- [ ] At least one test per new service method; one frontend test per important component.
- [ ] New DB changes are new Flyway migrations.
- [ ] `mvn verify`, `npm test` and `npm run build` pass locally.
- [ ] No secrets in code or git.
- [ ] Short explanation of new concepts included in the reply.
- [ ] Stopped for review.

## 14. Always / never

**Always:** server decides prices, ratings, availability, token amounts. Strip and resize uploads. Hide owner contact until ACCEPTED. Treat the payment webhook as the only truth. Keep AI answers grounded in database results. Keep code compact; comment only where needed.

**Never:** trust client values, return entities from controllers, call Axios from components, store JWT in localStorage, add unlisted libraries, commit `.env`, expose `SUPABASE_SERVICE_ROLE_KEY` to the frontend, edit an applied migration, let the AI book, pay or edit anything, let a Redis outage take the app down.
