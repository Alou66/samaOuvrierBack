-- ─── Données de démarrage ─────────────────────────────────────────────────────
-- Mot de passe de tous les comptes de démo : "demo"
-- Hash BCrypt (strength=10) de "demo"
-- $2a$10$6F8Ig.G2v.NiVcCiJZ1I0OiowGYIDv2Vj78KeN3Wik/2/0XSN4pIy

-- Villes
INSERT INTO cities (name) VALUES
    ('Dakar'),
    ('Thiès'),
    ('Saint-Louis'),
    ('Ziguinchor'),
    ('Kaolack'),
    ('Mbour'),
    ('Rufisque'),
    ('Touba');

-- Compte admin
INSERT INTO users (nom, email, telephone, password_hash, ville, role)
VALUES ('Admin SamaOuvrier', 'admin1@samaouvrier.sn', '33 111 11 11',
        '$2a\$10\$6F8Ig.G2v.NiVcCiJZ1I0OiowGYIDv2Vj78KeN3Wik/2/0XSN4pIy',
        'Dakar', 'ADMIN');

-- Client de démo
INSERT INTO users (nom, email, telephone, password_hash, ville, role)
VALUES ('Aissatou Diallo', 'aissatou.diallo@gmail.com', '77 123 45 67',
        '$2a$10$6F8Ig.G2v.NiVcCiJZ1I0OiowGYIDv2Vj78KeN3Wik/2/0XSN4pIy',
        'Dakar', 'CLIENT');

-- Ouvrier de démo (Plombier, Dakar, approuvé)
INSERT INTO users (nom, email, telephone, password_hash, ville, role)
VALUES ('Moussa Diop', 'moussa.diop@samaouvrier.sn', '77 456 78 90',
        '$2a$10$6F8Ig.G2v.NiVcCiJZ1I0OiowGYIDv2Vj78KeN3Wik/2/0XSN4pIy',
        'Dakar', 'WORKER');

INSERT INTO worker_profiles (id, metier, description, years_of_experience, note, rating_count,
                             is_available, is_verified, verification_status)
SELECT id, 'Plombier',
       'Plombier expérimenté depuis 10 ans, spécialisé en dépannage rapide et installation sanitaire.',
       10, 4.8, 32, TRUE, TRUE, 'APPROVED'
FROM users WHERE email = 'moussa.diop@samaouvrier.sn';

INSERT INTO worker_languages (worker_id, language)
SELECT id, 'Wolof'   FROM users WHERE email = 'moussa.diop@samaouvrier.sn';
INSERT INTO worker_languages (worker_id, language)
SELECT id, 'Français' FROM users WHERE email = 'moussa.diop@samaouvrier.sn';
