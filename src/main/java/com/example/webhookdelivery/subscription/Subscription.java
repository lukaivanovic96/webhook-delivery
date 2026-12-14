package com.example.webhookdelivery.subscription;

import java.time.Instant;
import java.util.Set;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A registered webhook subscriber. The secret is stored as-is because the worker
 * needs the raw value to compute the HMAC-SHA256 signature for each delivery.
 */
@Document("subscriptions")
public record Subscription(
        @Id String id,
        String url,
        String secret,
        Set<String> eventTypes,
        Instant createdAt) {
}
