package io.trellis.notification.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Row of {@code notification_stats}, keyed by the public notification code. Rows are written only
 * by native upserts (the projection and its rebuild), so the entity is read-only and has no
 * setters.
 */
@Entity
@Table(name = "notification_stats")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationStatsEntity {

  @Id
  @Column(name = "notification_code", nullable = false, length = 17)
  private String notificationCode;

  @Column(name = "publish_count", nullable = false)
  private int publishCount;

  @Column(name = "first_published_at")
  private Instant firstPublishedAt;

  @Column(name = "last_published_at")
  private Instant lastPublishedAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
