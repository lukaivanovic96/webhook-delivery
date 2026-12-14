package com.example.webhookdelivery.event;

import java.time.Instant;
import java.util.Map;

public record EventResponse(
        String id,
        String type,
        Map<String, Object> payload,
        Instant receivedAt) {

    static EventResponse from(Event event) {
        return new EventResponse(event.id(), event.type(), event.payload(), event.receivedAt());
    }
}
