package io.trellis.platform.events.persistence;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.UUID;
import lombok.*;

@Embeddable
public record ProcessedEventKey(String consumerName, UUID eventId) implements Serializable {}
