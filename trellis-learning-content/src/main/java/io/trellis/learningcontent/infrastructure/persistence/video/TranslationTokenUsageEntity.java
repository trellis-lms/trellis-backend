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

/** A row of {@code translation_provider_token_usage}: one provider on one UTC day. */
@Entity
@Table(name = "translation_provider_token_usage")
@Getter
@NoArgsConstructor
public class TranslationTokenUsageEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 16)
  private TranslationAiProvider provider;

  @Column(name = "usage_day", nullable = false)
  private LocalDate usageDay;

  @Column(name = "input_tokens", nullable = false)
  private long inputTokens;

  @Column(name = "output_tokens", nullable = false)
  private long outputTokens;
}
