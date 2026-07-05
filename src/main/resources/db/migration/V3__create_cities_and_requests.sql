-- ─── Table : cities ───────────────────────────────────────────────────────────

CREATE TABLE cities (
    id    BIGSERIAL    PRIMARY KEY,
    name  VARCHAR(100) NOT NULL UNIQUE
);

-- ─── Table : requests (demandes d'intervention) ───────────────────────────────

CREATE TABLE requests (
    id           BIGSERIAL      PRIMARY KEY,
    client_id    BIGINT         NOT NULL REFERENCES users(id),
    metier       VARCHAR(100)   NOT NULL,
    ville        VARCHAR(100)   NOT NULL,
    adresse      VARCHAR(255)   NOT NULL,
    description  TEXT           NOT NULL,
    budget       INT            CHECK (budget >= 0),
    urgency      urgency_level  NOT NULL DEFAULT 'NORMAL',
    status       request_status NOT NULL DEFAULT 'OPEN',
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    cancelled_at TIMESTAMPTZ
);

CREATE INDEX idx_requests_client_id ON requests(client_id);
CREATE INDEX idx_requests_status    ON requests(status);
CREATE INDEX idx_requests_metier    ON requests(metier);
CREATE INDEX idx_requests_ville     ON requests(ville);

-- ─── Table : request_photos ───────────────────────────────────────────────────

CREATE TABLE request_photos (
    id            BIGSERIAL    PRIMARY KEY,
    request_id    BIGINT       NOT NULL REFERENCES requests(id) ON DELETE CASCADE,
    photo_url     VARCHAR(500) NOT NULL,
    display_order SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_request_photos_request_id ON request_photos(request_id);
