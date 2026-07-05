-- ─── Table : users (clients, workers, admins) ────────────────────────────────

CREATE TABLE users (
    id                 BIGSERIAL       PRIMARY KEY,
    nom                VARCHAR(100)    NOT NULL,
    email              VARCHAR(150)    NOT NULL UNIQUE,
    telephone          VARCHAR(20),
    password_hash      VARCHAR(255)    NOT NULL,
    ville              VARCHAR(100),
    role               role_type       NOT NULL,
    photo_profil_url   VARCHAR(500),
    is_suspended       BOOLEAN         NOT NULL DEFAULT FALSE,
    suspension_reason  TEXT,
    created_at         TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email  ON users(email);
CREATE INDEX idx_users_role   ON users(role);
CREATE INDEX idx_users_ville  ON users(ville);

-- ─── Table : worker_profiles (extension ouvrier) ──────────────────────────────

CREATE TABLE worker_profiles (
    id                        BIGINT          PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    metier                    VARCHAR(100)    NOT NULL,
    description               TEXT,
    years_of_experience       SMALLINT        CHECK (years_of_experience >= 0 AND years_of_experience <= 60),
    note                      NUMERIC(3, 2)   NOT NULL DEFAULT 0,
    rating_count              INT             NOT NULL DEFAULT 0,
    is_available              BOOLEAN         NOT NULL DEFAULT TRUE,
    is_verified               BOOLEAN         NOT NULL DEFAULT FALSE,
    verification_status       verification_status NOT NULL DEFAULT 'PENDING',
    rejection_reason          TEXT,
    piece_identite_recto_url  VARCHAR(500),
    piece_identite_verso_url  VARCHAR(500),
    certificat_url            VARCHAR(500)
);

CREATE INDEX idx_worker_metier              ON worker_profiles(metier);
CREATE INDEX idx_worker_verification_status ON worker_profiles(verification_status);
CREATE INDEX idx_worker_is_available        ON worker_profiles(is_available);

-- ─── Table : worker_languages ─────────────────────────────────────────────────

CREATE TABLE worker_languages (
    worker_id  BIGINT       NOT NULL REFERENCES worker_profiles(id) ON DELETE CASCADE,
    language   VARCHAR(50)  NOT NULL,
    PRIMARY KEY (worker_id, language)
);
