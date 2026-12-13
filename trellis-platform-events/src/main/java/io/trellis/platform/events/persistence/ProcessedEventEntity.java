package io.trellis.platform.events.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "processed_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessedEventEntity {
  @EmbeddedId private ProcessedEventKey id;
  private String correlationId;
  private Instant processedAt;
}
