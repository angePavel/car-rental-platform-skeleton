-- =====================================================================
-- V1 : Schéma initial de la plateforme de car sharing
-- =====================================================================

-- Extension nécessaire pour la contrainte d'exclusion (V2)
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- =====================================================================
-- Table : users
-- =====================================================================
CREATE TABLE users (
                       id              UUID PRIMARY KEY,
                       username        VARCHAR(50)  NOT NULL UNIQUE,
                       firstname       VARCHAR(100) NOT NULL,
                       lastname        VARCHAR(100) NOT NULL,
                       email           VARCHAR(255) NOT NULL UNIQUE,
                       password        VARCHAR(255) NOT NULL,
                       role            VARCHAR(20)  NOT NULL,
                       kyc_status      VARCHAR(20),
                       version         BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_users_email ON users(email);

-- =====================================================================
-- Table : vehicles
-- =====================================================================
CREATE TABLE vehicles (
                          id              UUID PRIMARY KEY,
                          owner_id        UUID         NOT NULL,
                          brand           VARCHAR(50)  NOT NULL,
                          model           VARCHAR(50)  NOT NULL,
                          year            INTEGER      NOT NULL,
                          license_plate   VARCHAR(20)  NOT NULL UNIQUE,
                          daily_price     NUMERIC(10,2) NOT NULL,
                          city            VARCHAR(100) NOT NULL,
                          latitude        DOUBLE PRECISION NOT NULL,
                          longitude       DOUBLE PRECISION NOT NULL,
                          status          VARCHAR(20)  NOT NULL,
                          version         BIGINT       NOT NULL DEFAULT 0,
                          CONSTRAINT fk_vehicle_owner FOREIGN KEY (owner_id) REFERENCES users(id)
);

CREATE INDEX idx_vehicle_owner  ON vehicles(owner_id);
CREATE INDEX idx_vehicle_status ON vehicles(status);
CREATE INDEX idx_vehicle_city   ON vehicles(city);

-- =====================================================================
-- Table : bookings
-- =====================================================================
CREATE TABLE bookings (
                          id                  UUID PRIMARY KEY,
                          vehicle_id          UUID         NOT NULL,
                          renter_id           UUID         NOT NULL,
                          start_date          TIMESTAMP    NOT NULL,
                          end_date            TIMESTAMP    NOT NULL,
                          total_price         NUMERIC(10,2) NOT NULL,
                          status              VARCHAR(20)  NOT NULL,
                          client_request_id   UUID         NOT NULL UNIQUE,
                          version             BIGINT       NOT NULL DEFAULT 0,
                          CONSTRAINT fk_booking_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
                          CONSTRAINT fk_booking_renter  FOREIGN KEY (renter_id)  REFERENCES users(id),
                          CONSTRAINT chk_booking_dates  CHECK (end_date > start_date)
);

CREATE INDEX idx_booking_vehicle_dates ON bookings(vehicle_id, start_date, end_date);
CREATE INDEX idx_booking_renter        ON bookings(renter_id);
CREATE INDEX idx_booking_status        ON bookings(status);

-- =====================================================================
-- Table : payments
-- =====================================================================
CREATE TABLE payments (
                          id                  UUID PRIMARY KEY,
                          booking_id          UUID         NOT NULL,
                          amount              NUMERIC(10,2) NOT NULL,
                          currency            VARCHAR(3)   NOT NULL,
                          status              VARCHAR(20)  NOT NULL,
                          transaction_id      VARCHAR(255) UNIQUE,
                          idempotency_key     VARCHAR(255) UNIQUE,
                          version             BIGINT       NOT NULL DEFAULT 0,
                          CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
                          CONSTRAINT chk_payment_amount CHECK (amount > 0)
);

CREATE INDEX idx_payment_booking     ON payments(booking_id);
CREATE INDEX idx_payment_transaction ON payments(transaction_id);

-- =====================================================================
-- Table : notifications
-- =====================================================================
CREATE TABLE notifications (
                               id                  UUID PRIMARY KEY,
                               recipient_id        UUID         NOT NULL,
                               subject             VARCHAR(200) NOT NULL,
                               message             VARCHAR(2000) NOT NULL,
                               type                VARCHAR(50)  NOT NULL,
                               channel             VARCHAR(20)  NOT NULL,
                               read                BOOLEAN      NOT NULL DEFAULT FALSE,
                               created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
                               sent_at             TIMESTAMP,
                               delivery_status     VARCHAR(20)  NOT NULL,
                               version             BIGINT       NOT NULL DEFAULT 0,
                               CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_id) REFERENCES users(id)
);

CREATE INDEX idx_notification_recipient ON notifications(recipient_id);
CREATE INDEX idx_notification_read      ON notifications(recipient_id, read);