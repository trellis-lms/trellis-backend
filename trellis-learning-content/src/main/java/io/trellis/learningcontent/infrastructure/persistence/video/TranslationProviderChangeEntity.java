package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderChangeKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code translation_provider_change}; the rows of one save share a change set id. */
@Entity
@Table(name = "translation_provider_change")
@Getter
@NoArgsConstructor
public class TranslationProviderChangeEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "change_set_id", nullable = false)
  private Long changeSetId;

  @Column(name = "ordinal", nullable = false)
  private int ordinal;

  @Enumerated(EnumType.STRING)
  @Column(name = "kind", nullable = false, length = 16)
  private TranslationProviderChangeKind kind;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", length = 16)
  private TranslationAiProvider provider;

  @Column(name = "changed_by")
  private Long changedBy;

  @Column(name = "changed_at", nullable = false)
  private Instant changedAt;
}
