package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionCallOutcome;
import io.trellis.learningcontent.api.dto.CaptionReservationState;
import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code caption_source_reservation}: one call, reserved and then settled. */
@Entity
@Table(name = "caption_source_reservation")
@Getter
@NoArgsConstructor
public class CaptionSourceReservationEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "reservation_key", nullable = false, length = 128)
  private String reservationKey;

  @Enumerated(EnumType.STRING)
  @Column(name = "source", nullable = false, length = 16)
  private CaptionSource source;

  @Column(name = "usage_day", nullable = false)
  private LocalDate usageDay;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false, length = 16)
  private CaptionReservationState state;

  @Column(name = "cost_micros", nullable = false)
  private long costMicros;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", length = 16)
  private CaptionCallOutcome outcome;

  @Column(name = "duration_ms")
  private Long durationMs;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
