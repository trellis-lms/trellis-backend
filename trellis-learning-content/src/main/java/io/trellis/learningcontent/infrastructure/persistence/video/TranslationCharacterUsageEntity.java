package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code translation_provider_character_usage}: one provider's billing month. */
@Entity
@Table(name = "translation_provider_character_usage")
@Getter
@NoArgsConstructor
public class TranslationCharacterUsageEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 16)
  private TranslationAiProvider provider;

  @Column(name = "usage_month", nullable = false)
  private LocalDate usageMonth;

  @Column(name = "used", nullable = false)
  private long used;

  @Column(name = "reserved", nullable = false)
  private long reserved;

  @Column(name = "refused_limit")
  private Long refusedLimit;
}
