package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code caption_source_usage}: one source on one UTC day. */
@Entity
@Table(name = "caption_source_usage")
@Getter
@NoArgsConstructor
public class CaptionSourceUsageEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "source", nullable = false, length = 16)
  private CaptionSource source;

  @Column(name = "usage_day", nullable = false)
  private LocalDate usageDay;

  @Column(name = "calls", nullable = false)
  private int calls;

  @Column(name = "settled", nullable = false)
  private int settled;

  @Column(name = "successes", nullable = false)
  private int successes;

  @Column(name = "cost_micros", nullable = false)
  private long costMicros;
}
