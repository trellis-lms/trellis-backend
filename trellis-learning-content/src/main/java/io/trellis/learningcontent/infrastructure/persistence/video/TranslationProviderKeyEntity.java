package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code translation_provider_key}: a sealed key, never the key. */
@Entity
@Table(name = "translation_provider_key")
@Getter
@NoArgsConstructor
public class TranslationProviderKeyEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 16)
  private TranslationAiProvider provider;

  @Column(name = "key_id", nullable = false, length = 40)
  private String keyId;

  @Column(name = "nonce", nullable = false)
  private byte[] nonce;

  @Column(name = "ciphertext", nullable = false)
  private byte[] ciphertext;

  @Column(name = "last_four", nullable = false, length = 4)
  private String lastFour;

  @Column(name = "rejected_at")
  private Instant rejectedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "limit_kind", length = 16)
  private TranslationProviderLimit limit;

  @Column(name = "limited_at")
  private Instant limitedAt;

  @Column(name = "saved_by")
  private Long savedBy;

  @Column(name = "saved_at", nullable = false)
  private Instant savedAt;
}
