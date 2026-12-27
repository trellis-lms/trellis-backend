package io.trellis.learningcontent.infrastructure.persistence.video;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Singleton row of {@code caption_source_policy}; its version guards every setting. */
@Entity
@Table(name = "caption_source_policy")
@Getter
@NoArgsConstructor
public class CaptionSourcePolicyEntity {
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
}
