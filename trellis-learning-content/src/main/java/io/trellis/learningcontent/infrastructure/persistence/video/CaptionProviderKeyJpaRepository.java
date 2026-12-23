package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code caption_provider_key} (ADR 0004). */
public interface CaptionProviderKeyJpaRepository
    extends JpaRepository<CaptionProviderKeyEntity, Long> {

  @Query(value = "SELECT k.* FROM caption_provider_key k ORDER BY k.provider", nativeQuery = true)
  List<CaptionProviderKeyEntity> findEvery();

  @Query(value = "SELECT nextval('caption_provider_key_id_seq')", nativeQuery = true)
  long nextId();

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_provider_key
             SET rejected_at = :at
           WHERE provider = :provider
             AND id = :id
             AND rejected_at IS NULL
          """,
      nativeQuery = true)
  int markRejected(
      @Param("provider") String provider, @Param("id") long id, @Param("at") Instant at);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM caption_provider_key WHERE provider = :provider", nativeQuery = true)
  int deleteByProvider(@Param("provider") String provider);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO caption_provider_key
              (id, provider, key_id, nonce, ciphertext, last_four, saved_by, saved_at)
          VALUES (:id, :provider, :keyId, :nonce, :ciphertext, :lastFour, :by, :at)
          """,
      nativeQuery = true)
  void add(
      @Param("id") long id,
      @Param("provider") String provider,
      @Param("keyId") String keyId,
      @Param("nonce") byte[] nonce,
      @Param("ciphertext") byte[] ciphertext,
      @Param("lastFour") String lastFour,
      @Param("by") Long by,
      @Param("at") Instant at);
}
