package io.trellis.learningcontent.infrastructure.persistence.video;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Singleton row of {@code translation_provider_policy}; its version guards every setting. */
@Entity
@Table(name = "translation_provider_policy")
@Getter
@NoArgsConstructor
public class TranslationProviderPolicyEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Short id;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "updated_by")
  private Long updatedBy;

  @Column(name = "daily_requests_per_user", nullable = false)
  private int dailyRequestsPerUser;

  @Column(name = "daily_requests_total", nullable = false)
  private int dailyRequestsTotal;

  @Column(name = "max_transcript_chars", nullable = false)
  private int maxTranscriptChars;
}
