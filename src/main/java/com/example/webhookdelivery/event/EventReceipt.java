package com.example.webhookdelivery.event;

/**
 * Result of receiving an event.
 *
 * @param replayed true when the idempotency key was already used, so nothing new was stored
 */
public record EventReceipt(Event event, boolean replayed) {
}
