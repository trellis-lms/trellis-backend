package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code translation_provider_policy} (ADR 0004). */
public interface TranslationProviderPolicyJpaRepository
    extends JpaRepository<TranslationProviderPolicyEntity, Short> {
  @Query(value = "SELECT p.* FROM translation_provider_policy p WHERE p.id = 1", nativeQuery = true)
  Optional<TranslationProviderPolicyEntity> findSingleton();

  @Query(
      value = "SELECT p.* FROM translation_provider_policy p WHERE p.id = 1 FOR UPDATE",
      nativeQuery = true)
  Optional<TranslationProviderPolicyEntity> lockSingleton();

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_policy
             SET daily_requests_per_user = :perUser,
                 daily_requests_total = :total,
                 max_transcript_chars = :chars
           WHERE id = 1
          """,
      nativeQuery = true)
  int setLimits(
      @Param("perUser") int perUser, @Param("total") int total, @Param("chars") int chars);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_policy
             SET on_device_route = :onDevice,
                 other_browser_route = :otherBrowsers,
                 share_browser_translations = :share
           WHERE id = 1
          """,
      nativeQuery = true)
  int setRouting(
      @Param("onDevice") String onDevice,
      @Param("otherBrowsers") String otherBrowsers,
      @Param("share") boolean share);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          "UPDATE translation_provider_policy SET updated_at = :at, updated_by = :by WHERE id = 1",
      nativeQuery = true)
  int touch(@Param("at") Instant at, @Param("by") Long by);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_policy
             SET version = version + 1,
                 updated_at = :at,
                 updated_by = :by
           WHERE id = 1
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int advanceVersion(
      @Param("expectedVersion") long expectedVersion,
      @Param("at") Instant at,
      @Param("by") Long by);
}
