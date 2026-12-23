package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code caption_source_setting} (ADR 0004). */
public interface CaptionSourceSettingJpaRepository
    extends JpaRepository<CaptionSourceSettingEntity, Long> {

  @Query(value = "SELECT s.* FROM caption_source_setting s ORDER BY s.position", nativeQuery = true)
  List<CaptionSourceSettingEntity> findInOrder();

  /** {@code GREATEST} ignores a null, so a first rest takes {@code until} as it is. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_source_setting
             SET resting_until = GREATEST(resting_until, :until)
           WHERE source = :source
             AND (CAST(:provider AS varchar) IS NULL
                  OR EXISTS (SELECT 1 FROM caption_provider_key k
                              WHERE k.provider = CAST(:provider AS varchar)
                                AND k.id = CAST(:keyRevision AS bigint)))
          """,
      nativeQuery = true)
  int rest(
      @Param("source") String source,
      @Param("until") Instant until,
      @Param("provider") String provider,
      @Param("keyRevision") Long keyRevision);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE caption_source_setting SET resting_until = NULL WHERE source = :source",
      nativeQuery = true)
  int clearRest(@Param("source") String source);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_source_setting
             SET position = :position,
                 enabled = :enabled,
                 daily_cost_cap_micros = :costCap,
                 daily_call_cap = :callCap
           WHERE source = :source
          """,
      nativeQuery = true)
  int replace(
      @Param("source") String source,
      @Param("position") int position,
      @Param("enabled") boolean enabled,
      @Param("costCap") Long costCap,
      @Param("callCap") Integer callCap);
}
