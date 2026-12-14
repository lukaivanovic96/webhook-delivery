package com.example.webhookdelivery.subscription;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;

import org.springframework.stereotype.Service;

@Service
public class SubscriptionService {

    private final SubscriptionRepository repository;
    private final Clock clock;

    public SubscriptionService(SubscriptionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public Subscription create(CreateSubscriptionRequest request) {
        var subscription = new Subscription(
                null, // MongoDB assigns the id
                request.url(),
                request.secret(),
                Set.copyOf(request.eventTypes()),
                Instant.now(clock));
        return repository.save(subscription);
    }
}
