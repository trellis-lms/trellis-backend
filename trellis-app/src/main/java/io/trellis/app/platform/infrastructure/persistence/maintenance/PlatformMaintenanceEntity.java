package io.trellis.app.platform.infrastructure.persistence.maintenance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Singleton row of {@code platform_maintenance} ({@code id = 1}). */
@Entity
@Table(name = "platform_maintenance")
@Getter
@Setter
@NoArgsConstructor
public class PlatformMaintenanceEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Short id;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "title", nullable = false, length = 120)
  private String title;

  @Column(name = "message", nullable = false, length = 1000)
  private String message;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "updated_by")
  private Long updatedBy;
}
