-- Phase 0 core schema. Later phases add their own migrations.

CREATE TABLE users (
    id                    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email                 varchar(255) NOT NULL UNIQUE,
    password_hash         varchar(255) NOT NULL,
    role                  varchar(20) NOT NULL CHECK (role IN ('STUDENT', 'OWNER', 'ADMIN')),
    full_name             varchar(120) NOT NULL,
    phone                 varchar(20) NOT NULL,
    college_name          varchar(160),
    owner_verified        boolean NOT NULL DEFAULT false,
    verification_doc_path text,
    created_at            timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE localities (
    id   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name varchar(120) NOT NULL UNIQUE,
    lat  double precision NOT NULL,
    lng  double precision NOT NULL
);

CREATE TABLE colleges (
    id   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name varchar(160) NOT NULL UNIQUE,
    lat  double precision NOT NULL,
    lng  double precision NOT NULL
);

CREATE TABLE properties (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id      uuid NOT NULL REFERENCES users (id),
    locality_id   uuid NOT NULL REFERENCES localities (id),
    title         varchar(160) NOT NULL,
    description   text NOT NULL,
    address_line  varchar(255) NOT NULL,
    lat           double precision NOT NULL,
    lng           double precision NOT NULL,
    property_type varchar(20) NOT NULL CHECK (property_type IN ('FLAT', 'HOUSE', 'PG', 'HOSTEL')),
    gender_policy varchar(20) NOT NULL DEFAULT 'ANY'
                  CHECK (gender_policy IN ('ANY', 'MALE_ONLY', 'FEMALE_ONLY')),
    rules         text,
    status        varchar(20) NOT NULL DEFAULT 'DRAFT'
                  CHECK (status IN ('DRAFT', 'PENDING', 'PUBLISHED', 'PAUSED')),
    avg_rating    numeric(2, 1) NOT NULL DEFAULT 0 CHECK (avg_rating >= 0 AND avg_rating <= 5),
    review_count  integer NOT NULL DEFAULT 0 CHECK (review_count >= 0),
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE rooms (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    property_id       uuid NOT NULL REFERENCES properties (id) ON DELETE CASCADE,
    name              varchar(80) NOT NULL,
    room_type         varchar(20) NOT NULL CHECK (room_type IN ('PRIVATE', 'SHARED')),
    beds_total        integer NOT NULL CHECK (beds_total >= 0),
    beds_available    integer NOT NULL CHECK (beds_available >= 0 AND beds_available <= beds_total),
    monthly_rent      numeric(10, 2) NOT NULL CHECK (monthly_rent >= 0),
    deposit           numeric(10, 2) NOT NULL DEFAULT 0 CHECK (deposit >= 0),
    furnished         boolean NOT NULL DEFAULT false,
    attached_bath     boolean NOT NULL DEFAULT false,
    ac                boolean NOT NULL DEFAULT false,
    available_from    date NOT NULL,
    min_stay_months   integer NOT NULL DEFAULT 6 CHECK (min_stay_months > 0),
    last_confirmed_at timestamptz,
    version           bigint NOT NULL DEFAULT 0
);

CREATE TABLE amenities (
    id    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    code  varchar(40) NOT NULL UNIQUE,
    label varchar(80) NOT NULL
);

CREATE TABLE property_amenities (
    property_id uuid NOT NULL REFERENCES properties (id) ON DELETE CASCADE,
    amenity_id  uuid NOT NULL REFERENCES amenities (id) ON DELETE CASCADE,
    PRIMARY KEY (property_id, amenity_id)
);

CREATE TABLE photos (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    property_id  uuid NOT NULL REFERENCES properties (id) ON DELETE CASCADE,
    storage_path text NOT NULL,
    thumb_path   text,
    caption      varchar(200),
    sort_order   integer NOT NULL DEFAULT 0,
    is_cover     boolean NOT NULL DEFAULT false,
    created_at   timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE booking_requests (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id      uuid NOT NULL REFERENCES users (id),
    room_id         uuid NOT NULL REFERENCES rooms (id),
    type            varchar(20) NOT NULL CHECK (type IN ('VISIT', 'BOOKING')),
    status          varchar(20) NOT NULL DEFAULT 'PENDING'
                    CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'EXPIRED')),
    move_in_date    date NOT NULL,
    duration_months integer CHECK (duration_months > 0),
    message         text,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    responded_at    timestamptz
);

CREATE TABLE reviews (
    id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    property_id        uuid NOT NULL REFERENCES properties (id) ON DELETE CASCADE,
    student_id         uuid NOT NULL REFERENCES users (id),
    booking_request_id uuid NOT NULL REFERENCES booking_requests (id),
    rating_overall     integer NOT NULL CHECK (rating_overall BETWEEN 1 AND 5),
    rating_cleanliness integer NOT NULL CHECK (rating_cleanliness BETWEEN 1 AND 5),
    rating_safety      integer NOT NULL CHECK (rating_safety BETWEEN 1 AND 5),
    rating_value       integer NOT NULL CHECK (rating_value BETWEEN 1 AND 5),
    title              varchar(160),
    body               text NOT NULL,
    owner_reply        text,
    replied_at         timestamptz,
    status             varchar(20) NOT NULL DEFAULT 'VISIBLE' CHECK (status IN ('VISIBLE', 'HIDDEN')),
    created_at         timestamptz NOT NULL DEFAULT now(),
    UNIQUE (property_id, student_id)
);

CREATE TABLE favorites (
    student_id  uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    property_id uuid NOT NULL REFERENCES properties (id) ON DELETE CASCADE,
    created_at  timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (student_id, property_id)
);

CREATE TABLE reports (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id uuid NOT NULL REFERENCES users (id),
    property_id uuid REFERENCES properties (id) ON DELETE CASCADE,
    review_id   uuid REFERENCES reviews (id) ON DELETE CASCADE,
    reason      text NOT NULL,
    status      varchar(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    created_at  timestamptz NOT NULL DEFAULT now(),
    CHECK (property_id IS NOT NULL OR review_id IS NOT NULL)
);

CREATE TABLE email_logs (
    id       uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    to_email varchar(255) NOT NULL,
    type     varchar(40) NOT NULL,
    status   varchar(20) NOT NULL,
    error    text,
    sent_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_properties_status_locality ON properties (status, locality_id);
CREATE INDEX idx_rooms_property_rent ON rooms (property_id, monthly_rent);
CREATE INDEX idx_booking_requests_student ON booking_requests (student_id);
CREATE INDEX idx_booking_requests_room_status ON booking_requests (room_id, status);
CREATE INDEX idx_reviews_property ON reviews (property_id);
CREATE INDEX idx_photos_property_sort ON photos (property_id, sort_order);

-- One open request per student per room; the service also maps this to a clean 409.
CREATE UNIQUE INDEX uq_booking_requests_pending
    ON booking_requests (student_id, room_id)
    WHERE status = 'PENDING';
