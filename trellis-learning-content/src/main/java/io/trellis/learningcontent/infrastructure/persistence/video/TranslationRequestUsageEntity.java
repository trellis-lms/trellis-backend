package io.trellis.learningcontent.infrastructure.persistence.video;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code video_translation_request_usage}: one person on one UTC day. */
@Entity
@Table(name = "video_translation_request_usage")
@Getter
@NoArgsConstructor
public class TranslationRequestUsageEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "usage_day", nullable = false)
  private LocalDate usageDay;

  @Column(name = "requests", nullable = false)
  private int requests;
}
