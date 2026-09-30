-- =====================================================================
-- V2 : Interdire les réservations qui se chevauchent sur un même véhicule
-- =====================================================================
-- Cette contrainte garantit au niveau BASE DE DONNÉES que deux
-- réservations actives (PENDING ou CONFIRMED) ne peuvent pas se
-- chevaucher pour le même véhicule. Même si le code applicatif a un
-- bug, PostgreSQL refusera l'insertion.
-- =====================================================================

ALTER TABLE bookings
    ADD CONSTRAINT no_overlapping_bookings
    EXCLUDE USING gist (
    vehicle_id WITH =,
    tsrange(start_date, end_date, '[)') WITH &&
)
WHERE (status IN ('PENDING', 'CONFIRMED'));