-- Corrige le hash BCrypt du compte admin, inséré corrompu par V5__seed_data.sql
-- (les \$ dans la chaîne littérale ont été pris au pied de la lettre par PostgreSQL,
-- insérant des backslashes dans le hash stocké).
-- Mot de passe : "demo"
UPDATE users
SET password_hash = '$2a$10$6F8Ig.G2v.NiVcCiJZ1I0OiowGYIDv2Vj78KeN3Wik/2/0XSN4pIy'
WHERE email = 'admin1@samaouvrier.sn';
    