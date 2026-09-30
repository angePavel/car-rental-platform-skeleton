-- =====================================================================
-- V4 : Complète le schéma de la table event_publication
-- =====================================================================
-- Spring Modulith 2.1.1 attend des colonnes supplémentaires par
-- rapport à la version minimale créée en V3 :
--   - completion_attempts     : compteur de tentatives (retry)
--   - last_resubmission_date  : dernière reprise après échec
--   - status                  : état de la publication
-- =====================================================================

ALTER TABLE event_publication
    ADD COLUMN completion_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN last_resubmission_date TIMESTAMP WITH TIME ZONE,
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED';