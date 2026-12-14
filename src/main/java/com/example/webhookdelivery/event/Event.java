package com.example.webhookdelivery.event;

import java.time.Instant;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * An event received from a producer.
 *
 * <p>The unique index on {@code idempotencyKey} is what makes POST /events safe to retry:
 * even if two identical requests race, MongoDB lets only one insert win.
 * {@code requestHash} lets us tell a true retry apart from a different request
 * that reuses the same key.
 */
@Document("events")
public record Event(
        @Id String id,
        @Indexed(unique = true) String idempotencyKey,
        String type,
        Map<String, Object> payload,
        String requestHash,
        Instant receivedAt) {
}
