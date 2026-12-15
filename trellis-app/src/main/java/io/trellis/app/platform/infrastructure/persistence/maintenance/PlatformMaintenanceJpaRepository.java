package io.trellis.app.platform.infrastructure.persistence.maintenance;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code platform_maintenance} (ADR 0004). */
public interface PlatformMaintenanceJpaRepository
    extends JpaRepository<PlatformMaintenanceEntity, Short> {

  @Query(
      value =
          """
          SELECT m.* FROM platform_maintenance m
           WHERE m.id = 1
          """,
      nativeQuery = true)
  Optional<PlatformMaintenanceEntity> findSingleton();

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE platform_maintenance
             SET enabled = :enabled,
                 title = :title,
                 message = :message,
                 updated_at = :updatedAt,
                 updated_by = :updatedBy,
                 version = version + 1
           WHERE id = 1
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("enabled") boolean enabled,
      @Param("title") String title,
      @Param("message") String message,
      @Param("updatedAt") Instant updatedAt,
      @Param("updatedBy") Long updatedBy,
      @Param("expectedVersion") long expectedVersion);
}
