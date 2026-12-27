package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code caption_source_policy} (ADR 0004). */
public interface CaptionSourcePolicyJpaRepository
    extends JpaRepository<CaptionSourcePolicyEntity, Short> {

  @Query(value = "SELECT p.* FROM caption_source_policy p WHERE p.id = 1", nativeQuery = true)
  Optional<CaptionSourcePolicyEntity> findSingleton();

  @Query(
      value = "SELECT p.* FROM caption_source_policy p WHERE p.id = 1 FOR UPDATE",
      nativeQuery = true)
  Optional<CaptionSourcePolicyEntity> lockSingleton();

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE caption_source_policy SET daily_requests_per_user = :requests WHERE id = 1",
      nativeQuery = true)
  int setDailyRequestsPerUser(@Param("requests") int requests);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE caption_source_policy SET updated_at = :at, updated_by = :by WHERE id = 1",
      nativeQuery = true)
  int touch(@Param("at") Instant at, @Param("by") Long by);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_source_policy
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
