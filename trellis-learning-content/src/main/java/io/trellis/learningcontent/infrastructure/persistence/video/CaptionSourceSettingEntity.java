package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code caption_source_setting}; one per source, never added or removed at runtime. */
@Entity
@Table(name = "caption_source_setting")
@Getter
@NoArgsConstructor
public class CaptionSourceSettingEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "source", nullable = false, length = 16)
  private CaptionSource source;

  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "daily_cost_cap_micros")
  private Long dailyCostCapMicros;

  @Column(name = "daily_call_cap")
  private Integer dailyCallCap;

  @Column(name = "resting_until")
  private Instant restingUntil;
}
