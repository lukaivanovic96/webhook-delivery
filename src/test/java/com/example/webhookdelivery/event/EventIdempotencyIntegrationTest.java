package com.example.webhookdelivery.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Full stack against the docker-compose MongoDB (test database). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventIdempotencyIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    EventRepository repository;

    @Autowired
    ObjectMapper objectMapper;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void sameKeyAndBodyStoresEventOnce() throws Exception {
        String first = send("key-1", """
                {"type": "order.created", "payload": {"orderId": 42, "total": 9.99}}
                """).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(first).get("id").asText();

        // Same content, keys in a different order: still the same request.
        send("key-1", """
                {"payload": {"total": 9.99, "orderId": 42}, "type": "order.created"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        assertThat(repository.count()).isEqualTo(1);
        Event stored = repository.findById(id).orElseThrow();
        assertThat(stored.idempotencyKey()).isEqualTo("key-1");
        assertThat(stored.payload()).containsEntry("orderId", 42);
    }

    @Test
    void sameKeyWithDifferentBodyIsRejected() throws Exception {
        send("key-1", """
                {"type": "order.created", "payload": {"orderId": 42}}
                """).andExpect(status().isAccepted());

        send("key-1", """
                {"type": "order.created", "payload": {"orderId": 43}}
                """).andExpect(status().isConflict());

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void differentKeysStoreSeparateEvents() throws Exception {
        String body = """
                {"type": "order.created", "payload": {"orderId": 42}}
                """;
        send("key-1", body).andExpect(status().isAccepted());
        send("key-2", body).andExpect(status().isAccepted());

        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void uniqueIndexRejectsDuplicateKeyAtDatabaseLevel() {
        // This is the guarantee the service relies on when two requests race.
        Instant now = Instant.now();
        repository.insert(new Event(null, "key-1", "a", Map.of(), "h1", now));

        assertThatThrownBy(() -> repository.insert(new Event(null, "key-1", "b", Map.of(), "h2", now)))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private ResultActions send(String key, String body) throws Exception {
        return mvc.perform(post("/events").header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
