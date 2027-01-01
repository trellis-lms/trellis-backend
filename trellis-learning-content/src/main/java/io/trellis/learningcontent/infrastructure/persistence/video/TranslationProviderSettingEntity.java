package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code translation_provider_setting}: one provider and its place in the order. */
@Entity
@Table(name = "translation_provider_setting")
@Getter
@NoArgsConstructor
public class TranslationProviderSettingEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 16)
  private TranslationAiProvider provider;

  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "model", nullable = false, length = 100)
  private String model;

  @Column(name = "monthly_char_limit")
  private Long monthlyCharLimit;
}
