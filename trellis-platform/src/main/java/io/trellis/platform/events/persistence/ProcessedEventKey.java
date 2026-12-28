package io.trellis.platform.events.persistence;

import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record ProcessedEventKey(String consumerName, UUID eventId) implements Serializable {}
