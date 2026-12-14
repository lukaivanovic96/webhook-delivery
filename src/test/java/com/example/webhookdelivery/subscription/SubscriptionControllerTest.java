package com.example.webhookdelivery.subscription;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Web layer only: request validation and response shape. The service is mocked. */
@WebMvcTest(SubscriptionController.class)
class SubscriptionControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    SubscriptionService service;

    @Test
    void createsSubscriptionAndHidesSecret() throws Exception {
        given(service.create(any())).willReturn(new Subscription(
                "sub-1", "https://example.com/hook", "super-secret-value-123",
                Set.of("order.created"), Instant.parse("2026-01-01T00:00:00Z")));

        mvc.perform(post("/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url": "https://example.com/hook",
                                 "secret": "super-secret-value-123",
                                 "eventTypes": ["order.created"]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/subscriptions/sub-1"))
                .andExpect(jsonPath("$.id").value("sub-1"))
                .andExpect(jsonPath("$.url").value("https://example.com/hook"))
                .andExpect(jsonPath("$.eventTypes[0]").value("order.created"))
                .andExpect(jsonPath("$.createdAt").value("2026-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.secret").doesNotExist());
    }

    @Test
    void rejectsInvalidRequestWithFieldErrors() throws Exception {
        mvc.perform(post("/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url": "ftp://example.com",
                                 "secret": "short",
                                 "eventTypes": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.url").value(containsString("http or https")))
                .andExpect(jsonPath("$.errors.secret").exists())
                .andExpect(jsonPath("$.errors.eventTypes").exists());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsBlankEventType() throws Exception {
        mvc.perform(post("/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url": "https://example.com/hook",
                                 "secret": "super-secret-value-123",
                                 "eventTypes": [" "]}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
