package io.trellis.identity.infrastructure.persistence.guide;

import io.trellis.identity.domain.guide.GuideRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Row of {@code user_guide_preference}. {@code userId} is a plain column: the schema carries no
 * foreign key (ADR 0004). Rows are written by upsert only.
 */
@Entity
@Table(name = "user_guide_preference")
@Getter
@NoArgsConstructor
public class UserGuidePreferenceEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_guide_preference_ids")
  @SequenceGenerator(
      name = "user_guide_preference_ids",
      sequenceName = "user_guide_preference_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(name = "role", nullable = false, length = 16)
  private GuideRole role;

  @Column(name = "guide_key", nullable = false, length = 64)
  private String guideKey;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
