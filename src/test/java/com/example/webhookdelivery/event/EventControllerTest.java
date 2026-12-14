package com.example.webhookdelivery.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Web layer only: status codes, headers and validation. The service is mocked. */
@WebMvcTest(EventController.class)
class EventControllerTest {

    static final String BODY = """
            {"type": "order.created", "payload": {"orderId": 42}}
            """;

    static final Event EVENT = new Event("evt-1", "key-1", "order.created", Map.of("orderId", 42),
            "hash", Instant.parse("2026-01-01T00:00:00Z"));

    @Autowired
    MockMvc mvc;

    @MockitoBean
    EventService service;

    @Test
    void newEventReturns202() throws Exception {
        given(service.receive(eq("key-1"), any())).willReturn(new EventReceipt(EVENT, false));

        mvc.perform(post("/events").header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "/events/evt-1"))
                .andExpect(header().string("Idempotent-Replayed", "false"))
                .andExpect(jsonPath("$.id").value("evt-1"))
                .andExpect(jsonPath("$.type").value("order.created"))
                .andExpect(jsonPath("$.payload.orderId").value(42));
    }

    @Test
    void replayedEventReturns200() throws Exception {
        given(service.receive(eq("key-1"), any())).willReturn(new EventReceipt(EVENT, true));

        mvc.perform(post("/events").header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.id").value("evt-1"));
    }

    @Test
    void reusedKeyWithDifferentBodyReturns409() throws Exception {
        given(service.receive(eq("key-1"), any())).willThrow(new IdempotencyKeyConflictException("key-1"));

        mvc.perform(post("/events").header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Idempotency key reused"));
    }

    @Test
    void missingIdempotencyKeyReturns400() throws Exception {
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void blankIdempotencyKeyReturns400() throws Exception {
        mvc.perform(post("/events").header("Idempotency-Key", " ")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['Idempotency-Key']").exists());

        verifyNoInteractions(service);
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/events").header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.type").exists())
                .andExpect(jsonPath("$.errors.payload").exists());

        verifyNoInteractions(service);
    }
}
