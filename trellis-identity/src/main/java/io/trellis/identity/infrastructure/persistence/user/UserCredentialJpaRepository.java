package io.trellis.identity.infrastructure.persistence.user;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code user_credential} (ADR 0004). */
public interface UserCredentialJpaRepository extends JpaRepository<UserCredentialEntity, Long> {

  @Query(value = "SELECT c.* FROM user_credential c WHERE c.user_id = :userId", nativeQuery = true)
  Optional<UserCredentialEntity> findByUserId(@Param("userId") Long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
                    INSERT INTO user_credential
                           (user_id, password_hash, password_changed_at, must_change)
                    VALUES (:userId, :passwordHash, :changedAt, :mustChange)
                    ON CONFLICT (user_id) DO UPDATE
                       SET password_hash = excluded.password_hash,
                           password_changed_at = excluded.password_changed_at,
                           must_change = excluded.must_change
                    """,
      nativeQuery = true)
  int changePassword(
      @Param("userId") Long userId,
      @Param("passwordHash") String passwordHash,
      @Param("changedAt") Instant changedAt,
      @Param("mustChange") boolean mustChange);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM user_credential WHERE user_id = :userId", nativeQuery = true)
  int deleteByUser(@Param("userId") Long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
                    UPDATE user_credential
                       SET password_hash = :upgradedHash
                     WHERE user_id = :userId
                       AND password_hash = :currentHash
                    """,
      nativeQuery = true)
  int replaceHash(
      @Param("userId") Long userId,
      @Param("currentHash") String currentHash,
      @Param("upgradedHash") String upgradedHash);
}
