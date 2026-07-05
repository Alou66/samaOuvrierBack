-- ─── Unicité du téléphone ──────────────────────────────────────────────────
-- Normalise les numéros existants (retire espaces/points/tirets) pour que la
-- contrainte d'unicité compare des valeurs cohérentes avec ce que l'API
-- enregistre désormais (voir PhoneUtils.normalize).

UPDATE users
SET telephone = regexp_replace(telephone, '[^0-9]', '', 'g')
WHERE telephone IS NOT NULL;

-- Si plusieurs comptes existants partagent déjà le même numéro (données de
-- test créées avant l'ajout de cette contrainte), on ne supprime aucun
-- compte : seul le plus ancien conserve le numéro, les autres repassent à
-- NULL (téléphone alors à corriger manuellement pour ces comptes).
WITH duplicates AS (
    SELECT id,
           ROW_NUMBER() OVER (PARTITION BY telephone ORDER BY id) AS rn
    FROM users
    WHERE telephone IS NOT NULL
)
UPDATE users
SET telephone = NULL
WHERE id IN (SELECT id FROM duplicates WHERE rn > 1);

ALTER TABLE users
    ADD CONSTRAINT uq_users_telephone UNIQUE (telephone);
