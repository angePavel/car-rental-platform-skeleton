package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.application.port.out.ProcessedProviderEventPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Clock;

/**
 * ⚠️ "INSERT … ON CONFLICT DO NOTHING" : vérification et marquage en UNE requête atomique.
 * Un "SELECT puis INSERT" laisserait passer deux livraisons simultanées du même événement.
 * JdbcTemplate participe à la même transaction que JPA.
 */
@Component
public class ProcessedProviderEventAdapter implements ProcessedProviderEventPort {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public ProcessedProviderEventAdapter(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @Override
    public boolean markAsProcessed(String eventId) {
        int inserted = jdbcTemplate.update("""
                INSERT INTO payment_provider_events (event_id, received_at)
                VALUES (?, ?)
                ON CONFLICT (event_id) DO NOTHING
                """, eventId, Timestamp.from(clock.instant()));
        return inserted == 1;
    }
}
