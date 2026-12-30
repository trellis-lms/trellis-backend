package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code translation_provider_change} (ADR 0004). */
public interface TranslationProviderChangeJpaRepository
    extends JpaRepository<TranslationProviderChangeEntity, Long> {
  @Query(value = "SELECT nextval('translation_provider_change_set_id_seq')", nativeQuery = true)
  long nextChangeSetId();

  @Modifying
  @Query(
      value =
          """
          INSERT INTO translation_provider_change
              (change_set_id, ordinal, kind, provider, changed_by, changed_at)
          VALUES (:changeSetId, :ordinal, :kind, :provider, :by, :at)
          """,
      nativeQuery = true)
  void add(
      @Param("changeSetId") long changeSetId,
      @Param("ordinal") int ordinal,
      @Param("kind") String kind,
      @Param("provider") String provider,
      @Param("by") Long by,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT c.* FROM translation_provider_change c
           WHERE c.change_set_id IN (:changeSetIds)
           ORDER BY c.change_set_id DESC, c.ordinal
          """,
      nativeQuery = true)
  List<TranslationProviderChangeEntity> findByChangeSets(
      @Param("changeSetIds") Collection<Long> changeSetIds);
}
