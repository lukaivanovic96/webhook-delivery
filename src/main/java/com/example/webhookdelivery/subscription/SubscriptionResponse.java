package com.example.webhookdelivery.subscription;

import java.time.Instant;
import java.util.Set;

/** API view of a subscription. Deliberately leaves out the secret. */
public record SubscriptionResponse(
        String id,
        String url,
        Set<String> eventTypes,
        Instant createdAt) {

    static SubscriptionResponse from(Subscription subscription) {
        return new SubscriptionResponse(
                subscription.id(),
                subscription.url(),
                subscription.eventTypes(),
                subscription.createdAt());
    }
}
