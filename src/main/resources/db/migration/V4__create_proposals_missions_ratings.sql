-- ─── Table : proposals (propositions des ouvriers) ───────────────────────────

CREATE TABLE proposals (
    id                          BIGSERIAL       PRIMARY KEY,
    request_id                  BIGINT          NOT NULL REFERENCES requests(id),
    worker_id                   BIGINT          NOT NULL REFERENCES users(id),
    price                       INT             NOT NULL CHECK (price >= 0),
    estimated_duration_minutes  INT             NOT NULL CHECK (estimated_duration_minutes > 0),
    message                     TEXT,
    status                      proposal_status NOT NULL DEFAULT 'PENDING',
    expires_at                  TIMESTAMPTZ,
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    withdrawn_at                TIMESTAMPTZ,

    -- Un ouvrier ne peut faire qu'une seule proposition par demande
    CONSTRAINT uq_proposal_per_worker_request UNIQUE (request_id, worker_id)
);

CREATE INDEX idx_proposals_request_id ON proposals(request_id);
CREATE INDEX idx_proposals_worker_id  ON proposals(worker_id);
CREATE INDEX idx_proposals_status     ON proposals(status);

-- ─── Table : missions ─────────────────────────────────────────────────────────

CREATE TABLE missions (
    id                          BIGSERIAL       PRIMARY KEY,
    request_id                  BIGINT          NOT NULL REFERENCES requests(id),
    proposal_id                 BIGINT          REFERENCES proposals(id),
    client_id                   BIGINT          NOT NULL REFERENCES users(id),
    worker_id                   BIGINT          NOT NULL REFERENCES users(id),
    price                       INT             NOT NULL CHECK (price >= 0),
    estimated_duration_minutes  INT             NOT NULL CHECK (estimated_duration_minutes > 0),
    status                      mission_status  NOT NULL DEFAULT 'PENDING',
    accepted_at                 TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    started_at                  TIMESTAMPTZ,
    completed_at                TIMESTAMPTZ,
    cancelled_at                TIMESTAMPTZ
);

CREATE INDEX idx_missions_client_id  ON missions(client_id);
CREATE INDEX idx_missions_worker_id  ON missions(worker_id);
CREATE INDEX idx_missions_request_id ON missions(request_id);
CREATE INDEX idx_missions_status     ON missions(status);

-- ─── Table : ratings (avis clients sur les ouvriers) ─────────────────────────

CREATE TABLE ratings (
    id          BIGSERIAL   PRIMARY KEY,
    mission_id  BIGINT      NOT NULL REFERENCES missions(id),
    worker_id   BIGINT      NOT NULL REFERENCES users(id),
    client_id   BIGINT      NOT NULL REFERENCES users(id),
    rating      SMALLINT    NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- Un seul avis par mission
    CONSTRAINT uq_rating_per_mission UNIQUE (mission_id)
);

CREATE INDEX idx_ratings_worker_id ON ratings(worker_id);
CREATE INDEX idx_ratings_client_id ON ratings(client_id);
