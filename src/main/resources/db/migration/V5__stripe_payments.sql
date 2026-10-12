-- =====================================================================
-- V5 : Paiement réel (Stripe) avec empreinte bancaire
-- =====================================================================
-- 1. payments devient GÉNÉRIQUE : il paie une "référence" opaque et ne connaît
--    plus la table bookings (plus de clé étrangère entre modules).
-- 2. Nouveau cycle de vie : AWAITING_AUTHORIZATION → AUTHORIZED → CAPTURED → …
-- 3. Mémoire des événements Stripe déjà reçus (livraison "au moins une fois").
-- 4. bookings : nouvel état AWAITING_PAYMENT (le créneau est tenu pendant le
--    paiement) et échéances de paiement / de confirmation.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1 & 2. payments
-- ---------------------------------------------------------------------
ALTER TABLE payments DROP CONSTRAINT fk_payment_booking;
DROP INDEX IF EXISTS idx_payment_booking;
ALTER TABLE payments RENAME COLUMN booking_id TO reference_id;

-- Le payeur était déduit de la réservation : on le reprend pour les paiements existants
ALTER TABLE payments ADD COLUMN payer_id UUID;
UPDATE payments p SET payer_id = b.renter_id FROM bookings b WHERE b.id = p.reference_id;
DELETE FROM payments WHERE payer_id IS NULL;
ALTER TABLE payments ALTER COLUMN payer_id SET NOT NULL;

-- Colonnes de l'ancien faux prestataire, remplacées par les identifiants Stripe
ALTER TABLE payments DROP COLUMN transaction_id;
ALTER TABLE payments DROP COLUMN idempotency_key;

ALTER TABLE payments
    ALTER COLUMN status TYPE VARCHAR(30),
    ADD COLUMN cancellation_reason  VARCHAR(30),
    ADD COLUMN refunded_amount      NUMERIC(10,2),
    ADD COLUMN provider_session_id  VARCHAR(255),
    ADD COLUMN provider_payment_id  VARCHAR(255),
    ADD COLUMN provider_refund_id   VARCHAR(255),
    ADD COLUMN checkout_url         VARCHAR(2048),
    ADD COLUMN expires_at           TIMESTAMP WITH TIME ZONE,
    ADD COLUMN created_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW();

-- Anciens statuts (faux prestataire) → nouveau cycle de vie
UPDATE payments SET status = CASE status
    WHEN 'SUCCESS' THEN 'CAPTURED'
    WHEN 'FAILED'  THEN 'CAPTURE_FAILED'
    WHEN 'PENDING' THEN 'CANCELLED'
    ELSE status
END;

-- Un seul paiement par référence (idempotence de l'ouverture)
ALTER TABLE payments ADD CONSTRAINT uq_payment_reference UNIQUE (reference_id);
ALTER TABLE payments ADD CONSTRAINT uq_payment_provider_session UNIQUE (provider_session_id);
ALTER TABLE payments ADD CONSTRAINT uq_payment_provider_payment UNIQUE (provider_payment_id);

-- Réconciliation : paiements encore en attente, par ancienneté
CREATE INDEX idx_payment_status_created ON payments(status, created_at);

-- ---------------------------------------------------------------------
-- 3. Événements Stripe déjà reçus
-- ---------------------------------------------------------------------
CREATE TABLE payment_provider_events (
    event_id    VARCHAR(255) PRIMARY KEY,
    received_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- ---------------------------------------------------------------------
-- 4. bookings
-- ---------------------------------------------------------------------
ALTER TABLE bookings
    ADD COLUMN payment_deadline      TIMESTAMP WITH TIME ZONE,
    ADD COLUMN confirmation_deadline TIMESTAMP WITH TIME ZONE;

-- Le créneau est aussi tenu pendant le paiement : la contrainte d'exclusion inclut AWAITING_PAYMENT
ALTER TABLE bookings DROP CONSTRAINT no_overlapping_bookings;
ALTER TABLE bookings
    ADD CONSTRAINT no_overlapping_bookings
    EXCLUDE USING gist (
        vehicle_id WITH =,
        tsrange(start_date, end_date, '[)') WITH &&
    )
    WHERE (status IN ('AWAITING_PAYMENT', 'PENDING', 'CONFIRMED'));

-- Tâche planifiée : réservations en attente du propriétaire, par échéance
CREATE INDEX idx_booking_confirmation_deadline
    ON bookings(confirmation_deadline)
    WHERE status = 'PENDING';
