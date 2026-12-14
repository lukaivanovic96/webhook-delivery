package com.example.webhookdelivery.subscription;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateSubscriptionRequest(
        @NotBlank
        @Size(max = 2048)
        @Pattern(regexp = "https?://\\S+", message = "must be an http or https URL")
        String url,

        @NotBlank
        @Size(min = 16, max = 256)
        String secret,

        @NotEmpty
        Set<@NotBlank String> eventTypes) {
}
