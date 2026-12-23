package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code caption_source_change} (ADR 0004). */
public interface CaptionSourceChangeJpaRepository
    extends JpaRepository<CaptionSourceChangeEntity, Long> {

  @Query(value = "SELECT nextval('caption_source_change_set_id_seq')", nativeQuery = true)
  long nextChangeSetId();

  @Modifying
  @Query(
      value =
          """
          INSERT INTO caption_source_change
              (change_set_id, ordinal, kind, source, provider, changed_by, changed_at)
          VALUES (:changeSetId, :ordinal, :kind, :source, :provider, :by, :at)
          """,
      nativeQuery = true)
  void add(
      @Param("changeSetId") long changeSetId,
      @Param("ordinal") int ordinal,
      @Param("kind") String kind,
      @Param("source") String source,
      @Param("provider") String provider,
      @Param("by") Long by,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT c.* FROM caption_source_change c
           WHERE c.change_set_id IN (:changeSetIds)
           ORDER BY c.change_set_id DESC, c.ordinal
          """,
      nativeQuery = true)
  List<CaptionSourceChangeEntity> findByChangeSets(
      @Param("changeSetIds") Collection<Long> changeSetIds);
}
