package io.trellis.identity.infrastructure.persistence.user;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Native SQL over the identity rows an account erasure touches (ADR 0004). */
public interface IdentityErasureRepository extends Repository<UserEntity, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM identity_mail_job
           WHERE action_hash IN (SELECT token_hash FROM user_action_token WHERE user_id = :userId)
          """)
  void deleteMailJobs(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM user_action_token WHERE user_id = :userId
          """)
  void deleteActionTokens(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM oauth_link_request WHERE user_id = :userId
          """)
  void deleteLinkRequests(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM user_identity WHERE user_id = :userId
          """)
  void deleteExternalIdentities(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM user_credential WHERE user_id = :userId
          """)
  void deleteCredential(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM preview_session WHERE user_id = :userId
          """)
  void deletePreviews(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM user_session WHERE user_id = :userId
          """)
  void deleteSessions(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM role_grant WHERE user_id = :userId
          """)
  void deleteRoleGrants(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM role_grant_removal WHERE user_id = :userId
          """)
  void deleteRoleGrantRemovals(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM user_guide_preference WHERE user_id = :userId
          """)
  void deleteGuidePreferences(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM user_feedback WHERE user_id = :userId
          """)
  void deleteFeedback(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE user_session_history
             SET ended_at = coalesce(ended_at, :now), end_reason = coalesce(end_reason, :endReason),
                 client_ip = NULL, user_agent = NULL
           WHERE user_id = :userId
          """)
  void clearSignInHistory(long userId, Instant now, String endReason);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE user_admin_action SET reason = :erased WHERE user_id = :userId
          """)
  void eraseAdminReasons(long userId, String erased);
}
