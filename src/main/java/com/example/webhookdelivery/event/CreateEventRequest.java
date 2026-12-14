package com.example.webhookdelivery.event;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEventRequest(
        @NotBlank
        @Size(max = 200)
        String type,

        @NotNull
        Map<String, Object> payload) {
}
