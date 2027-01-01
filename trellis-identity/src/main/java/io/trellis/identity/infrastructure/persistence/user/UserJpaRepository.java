package io.trellis.identity.infrastructure.persistence.user;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Every statement here is native SQL against the real tables (ADR 0004): the text in this file is
 * the text the database runs, so it can be pasted into psql and explained as written.
 *
 * <p>Enum columns are bound as text, because a native statement goes to the driver without
 * Hibernate's enum conversion. The caller passes {@code UserStatus.ACTIVE.name()}, never a bare
 * literal.
 */
public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

  @Query(value = "SELECT u.* FROM users u WHERE u.id = :id FOR UPDATE", nativeQuery = true)
  Optional<UserEntity> lockById(@Param("id") Long id);

  /**
   * The user behind an external identity, in one indexed read: the unique key {@code (issuer, kind,
   * external_id)} finds the identity, the primary key finds the user. This is the only statement a
   * repeat sign-in of a known principal runs.
   */
  @Query(
      value =
          """
          SELECT u.*
            FROM user_identity i
            JOIN users u ON u.id = i.user_id
           WHERE i.issuer = :issuer
             AND i.kind = :kind
             AND i.external_id = :externalId
          """,
      nativeQuery = true)
  Optional<UserEntity> findByExternalIdentity(
      @Param("issuer") String issuer,
      @Param("kind") String kind,
      @Param("externalId") String externalId);

  @Query(value = "SELECT u.* FROM users u WHERE u.email = :email", nativeQuery = true)
  Optional<UserEntity> findByEmail(@Param("email") String email);

  @Query(value = "SELECT u.id FROM users u WHERE u.email = :email", nativeQuery = true)
  Optional<Long> findIdByEmail(@Param("email") String email);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE users
             SET display_name = :displayName,
                 updated_at = :changedAt
           WHERE id = :userId
          """,
      nativeQuery = true)
  int changeDisplayName(
      @Param("userId") Long userId,
      @Param("displayName") String displayName,
      @Param("changedAt") Instant changedAt);

  @Query(
      value =
          """
          SELECT i.user_id
            FROM user_identity i
           WHERE i.issuer = :issuer
             AND i.kind = :kind
             AND i.external_id = :externalId
          """,
      nativeQuery = true)
  Optional<Long> findIdByExternalIdentity(
      @Param("issuer") String issuer,
      @Param("kind") String kind,
      @Param("externalId") String externalId);

  /** The row is locked by the caller, which has already checked that the transition is legal. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE users
             SET status = :status,
                 updated_at = :changedAt
           WHERE id = :userId
          """,
      nativeQuery = true)
  int changeStatus(
      @Param("userId") Long userId,
      @Param("status") String status,
      @Param("changedAt") Instant changedAt);

  /**
   * Guarded by the current status, so a replayed verification link changes nothing.
   *
   * <p>{@code flushAutomatically} and {@code clearAutomatically} are not decoration: a native
   * update is invisible to the persistence context, so without them a pending insert could run
   * after this statement, and an user already loaded would keep its stale status for the rest of
   * the transaction.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
                    UPDATE users
                       SET status = :activeStatus,
                           email_verified_at = :verifiedAt,
                           updated_at = :verifiedAt
                     WHERE id = :userId
                       AND status = :pendingStatus
                    """,
      nativeQuery = true)
  int markEmailVerified(
      @Param("userId") Long userId,
      @Param("verifiedAt") Instant verifiedAt,
      @Param("activeStatus") String activeStatus,
      @Param("pendingStatus") String pendingStatus);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE users
             SET email = :email,
                 email_verified_at = :changedAt,
                 status = CASE WHEN status = :pendingStatus THEN :activeStatus ELSE status END,
                 updated_at = :changedAt
           WHERE id = :userId
          """,
      nativeQuery = true)
  int changeEmail(
      @Param("userId") Long userId,
      @Param("email") String email,
      @Param("changedAt") Instant changedAt,
      @Param("activeStatus") String activeStatus,
      @Param("pendingStatus") String pendingStatus);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE users
             SET email = NULL,
                 display_name = :deletedName,
                 status = :disabledStatus,
                 email_verified_at = NULL,
                 updated_at = :changedAt
           WHERE id = :userId
          """,
      nativeQuery = true)
  int anonymise(
      @Param("userId") Long userId,
      @Param("deletedName") String deletedName,
      @Param("disabledStatus") String disabledStatus,
      @Param("changedAt") Instant changedAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM users WHERE id = :userId", nativeQuery = true)
  void deleteRow(@Param("userId") Long userId);
}
