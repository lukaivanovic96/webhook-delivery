package com.example.webhookdelivery.event;

import java.net.URI;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events")
public class EventController {

    static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    static final String REPLAYED = "Idempotent-Replayed";

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    /**
     * 202 Accepted for a new event (delivery happens later, asynchronously).
     * 200 OK with the original event when the same key and body are sent again.
     */
    @PostMapping
    public ResponseEntity<EventResponse> receive(
            @RequestHeader(IDEMPOTENCY_KEY) @NotBlank @Size(max = 255) String idempotencyKey,
            @Valid @RequestBody CreateEventRequest request) {
        var receipt = service.receive(idempotencyKey, request);
        var event = receipt.event();
        var response = receipt.replayed() ? ResponseEntity.ok() : ResponseEntity.accepted();
        return response
                .location(URI.create("/events/" + event.id()))
                .header(REPLAYED, String.valueOf(receipt.replayed()))
                .body(EventResponse.from(event));
    }
}
