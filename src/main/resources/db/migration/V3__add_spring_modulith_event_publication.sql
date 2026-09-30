-- =====================================================================
-- V3 : Table du pattern Outbox de Spring Modulith
-- =====================================================================
-- Spring Modulith utilise cette table pour garantir la publication
-- fiable des événements métier (Outbox Pattern) :
--   1. L'événement est persisté DANS LA MÊME TRANSACTION que la donnée métier.
--   2. Un worker le publie ensuite aux consommateurs.
--   3. En cas de crash, l'événement est rejoué.
-- =====================================================================

CREATE TABLE event_publication (
                                   id                UUID PRIMARY KEY,
                                   listener_id       TEXT NOT NULL,
                                   event_type        TEXT NOT NULL,
                                   serialized_event  TEXT NOT NULL,
                                   publication_date  TIMESTAMP WITH TIME ZONE NOT NULL,
                                   completion_date   TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_event_publication_incomplete
    ON event_publication(completion_date)
    WHERE completion_date IS NULL;