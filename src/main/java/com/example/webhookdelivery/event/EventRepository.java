package com.example.webhookdelivery.event;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface EventRepository extends MongoRepository<Event, String> {

    Optional<Event> findByIdempotencyKey(String idempotencyKey);
}
