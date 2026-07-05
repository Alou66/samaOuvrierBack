-- ────────────────────────────────────────────────────────────────────────────
-- V6 : Table de référence des métiers gérée par l'admin
-- ────────────────────────────────────────────────────────────────────────────

CREATE TABLE metiers (
    id   BIGSERIAL    PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    CONSTRAINT uq_metier_name UNIQUE (name)
);

-- Données initiales : métiers courants au Sénégal
INSERT INTO metiers (name) VALUES
    ('Carreleur'),
    ('Chauffeur'),
    ('Climaticien'),
    ('Électricien'),
    ('Informaticien'),
    ('Jardinier'),
    ('Maçon'),
    ('Mécanicien'),
    ('Menuisier'),
    ('Peintre'),
    ('Plombier'),
    ('Soudeur');
