package com.example.webhookdelivery.event;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class EventService {

    private final EventRepository repository;
    private final Clock clock;
    private final ObjectMapper canonicalMapper;

    public EventService(EventRepository repository, Clock clock, ObjectMapper objectMapper) {
        this.repository = repository;
        this.clock = clock;
        // Sorted map keys: {"a":1,"b":2} and {"b":2,"a":1} hash the same.
        this.canonicalMapper = objectMapper.copy().enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);
    }

    public EventReceipt receive(String idempotencyKey, CreateEventRequest request) {
        String requestHash = hash(request);

        var existing = repository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), requestHash);
        }

        try {
            var event = new Event(null, idempotencyKey, request.type(), request.payload(),
                    requestHash, Instant.now(clock));
            return new EventReceipt(repository.insert(event), false);
        } catch (DuplicateKeyException e) {
            // A concurrent request with the same key inserted first; treat ours as a retry of it.
            var winner = repository.findByIdempotencyKey(idempotencyKey).orElseThrow(() -> e);
            return replay(winner, requestHash);
        }
    }

    private EventReceipt replay(Event existing, String requestHash) {
        if (!existing.requestHash().equals(requestHash)) {
            throw new IdempotencyKeyConflictException(existing.idempotencyKey());
        }
        return new EventReceipt(existing, true);
    }

    private String hash(CreateEventRequest request) {
        try {
            byte[] json = canonicalMapper.writeValueAsString(request).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json));
        } catch (JsonProcessingException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Could not hash event request", e);
        }
    }
}
