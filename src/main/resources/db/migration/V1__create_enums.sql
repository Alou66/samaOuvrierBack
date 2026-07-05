-- ─── Types ENUM PostgreSQL ───────────────────────────────────────────────────

CREATE TYPE role_type AS ENUM ('CLIENT', 'WORKER', 'ADMIN');

CREATE TYPE verification_status AS ENUM ('PENDING', 'APPROVED', 'REJECTED');

CREATE TYPE request_status AS ENUM (
    'OPEN',
    'PROPOSALS_SENT',
    'SELECTED',
    'IN_PROGRESS',
    'CLOSED',
    'CANCELLED'
);

CREATE TYPE proposal_status AS ENUM (
    'PENDING',
    'ACCEPTED',
    'REJECTED',
    'WITHDRAWN',
    'EXPIRED'
);

CREATE TYPE mission_status AS ENUM (
    'PENDING',
    'STARTED',
    'COMPLETED',
    'CANCELLED'
);

CREATE TYPE urgency_level AS ENUM ('LOW', 'NORMAL', 'HIGH');
