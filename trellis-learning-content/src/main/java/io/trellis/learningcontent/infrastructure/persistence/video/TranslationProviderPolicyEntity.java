package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.OnDeviceRoute;
import io.trellis.learningcontent.api.dto.OtherBrowserRoute;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

  @Enumerated(EnumType.STRING)
  @Column(name = "on_device_route", nullable = false, length = 24)
  private OnDeviceRoute onDeviceRoute;

  @Enumerated(EnumType.STRING)
  @Column(name = "other_browser_route", nullable = false, length = 8)
  private OtherBrowserRoute otherBrowserRoute;

  @Column(name = "share_browser_translations", nullable = false)
  private boolean shareBrowserTranslations;
}
