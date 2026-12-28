package io.trellis.platform.aspect.idempotency.persistence;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface IdempotencyRecordRepository
    extends Repository<IdempotencyRecordEntity, IdempotencyRecordKey> {

  @Modifying
  @Query(
      nativeQuery = true,
      value =
          """
        INSERT INTO idempotency_record (scope, idem_key, status, created_at, updated_at, expires_at)
                    VALUES (:scope, :key, :inProgress, :now, :now, :expiresAt)
                    ON CONFLICT (scope, idem_key) DO UPDATE
                       SET status = EXCLUDED.status, response = NULL, created_at = :now, updated_at = :now,
                           expires_at = :expiresAt
                     WHERE idempotency_record.expires_at <= :now
        """)
  int claim(String scope, String key, String inProgress, Instant now, Instant expiresAt);

  @Query(
      nativeQuery = true,
      value = "SELECT * FROM idempotency_record WHERE scope = :scope AND idem_key = :key")
  Optional<IdempotencyRecordEntity> findRecord(String scope, String key);

  @Modifying
  @Query(
      nativeQuery = true,
      value =
          "UPDATE idempotency_record SET status = :completed, response = :response, updated_at = :now, expires_at = :expiresAt WHERE scope = :scope AND idem_key = :key")
  void complete(
      String scope, String key, String completed, String response, Instant now, Instant expiresAt);

  @Modifying
  @Query(
      nativeQuery = true,
      value =
          "DELETE FROM idempotency_record WHERE scope = :scope AND idem_key = :key AND status = :inProgress")
  void release(String scope, String key, String inProgress);

  @Modifying(clearAutomatically = true)
  @Query(nativeQuery = true, value = "DELETE FROM idempotency_record WHERE expires_at <= :now")
  void purge(Instant now);
}
