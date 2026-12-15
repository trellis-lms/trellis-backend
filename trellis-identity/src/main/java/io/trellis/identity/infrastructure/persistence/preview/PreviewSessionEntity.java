package io.trellis.identity.infrastructure.persistence.preview;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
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
import lombok.Setter;

/**
 * Row of {@code preview_session}. {@code userId} and {@code userSessionId} are plain columns: the
 * schema carries no foreign key (ADR 0004).
 */
@Entity
@Table(name = "preview_session")
@Getter
@Setter
@NoArgsConstructor
public class PreviewSessionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "preview_session_ids")
  @SequenceGenerator(
      name = "preview_session_ids",
      sequenceName = "preview_session_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "user_session_id")
  private Long userSessionId;

  @Enumerated(EnumType.STRING)
  @Column(name = "audience", nullable = false, length = 16)
  private PreviewAudience audience;

  @Column(name = "resource_type", nullable = false, length = 60)
  private String resourceType;

  @Column(name = "resource_id", nullable = false, length = 200)
  private String resourceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "content_version", nullable = false, length = 16)
  private PreviewContentVersion contentVersion;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "ended_at")
  private Instant endedAt;
}
