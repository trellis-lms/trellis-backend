package io.trellis.identity.infrastructure.persistence.authorization;

import java.time.Instant;
import java.util.Set;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RoleGrantRepository extends Repository<RoleGrantEntity, Long> {
  @Query(
      nativeQuery = true,
      value =
          """
            INSERT INTO role_grant
                   (user_id, role_id, scope_type, scope_id, granted_at, granted_by, expires_at)
            VALUES (:userId, :roleId, :scopeType, :scopeId, :grantedAt, :grantedBy, :expiresAt)
            ON CONFLICT (user_id, role_id, scope_type, scope_id) DO UPDATE
               SET granted_at = EXCLUDED.granted_at,
                   granted_by = EXCLUDED.granted_by,
                   expires_at = EXCLUDED.expires_at
            RETURNING id
            """)
  long upsert(
      Long userId,
      Long roleId,
      String scopeType,
      String scopeId,
      Instant grantedAt,
      String grantedBy,
      Instant expiresAt);

  @Query(
      nativeQuery = true,
      value =
          """
            SELECT DISTINCT r.name
              FROM role_grant rg
              JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
             WHERE rg.user_id = :userId
               AND rg.scope_type = :scopeType
               AND rg.scope_id = :scopeId
               AND (rg.expires_at IS NULL OR rg.expires_at > :now)
            """)
  Set<String> rolesAtScope(Long userId, String scopeType, String scopeId, Instant now);

  /**
   * True when the user is an active person holding the permission through an unexpired global grant
   * of a system role, and no other active person does. Holders are resolved with the same joins as
   * {@code RolePermissionRepository#forSubject}: grant, system role, role_permission.
   */
  @Query(
      nativeQuery = true,
      value =
          """
            WITH holders AS (
                SELECT DISTINCT rg.user_id
                  FROM role_grant rg
                  JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
                  JOIN role_permission rp ON rp.role_id = r.id AND rp.permission = :permission
                  JOIN users u ON u.id = rg.user_id
                              AND u.status = :activeStatus
                              AND u.type = :personType
                 WHERE rg.scope_type = :global
                   AND rg.scope_id = :global
                   AND (rg.expires_at IS NULL OR rg.expires_at > :now)
            )
            SELECT EXISTS (SELECT 1 FROM holders WHERE user_id = :userId)
               AND NOT EXISTS (SELECT 1 FROM holders WHERE user_id <> :userId)
            """)
  boolean isOnlyActiveHolder(
      Long userId,
      String permission,
      String activeStatus,
      String personType,
      String global,
      Instant now);

  /** Whether the grant is global and its system role carries the permission, whoever holds it. */
  @Query(
      nativeQuery = true,
      value =
          """
            SELECT EXISTS (
                SELECT 1
                  FROM role_grant rg
                  JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
                  JOIN role_permission rp ON rp.role_id = r.id AND rp.permission = :permission
                 WHERE rg.id = :grantId
                   AND rg.scope_type = :global
                   AND rg.scope_id = :global)
            """)
  boolean carriesPermissionGlobally(long grantId, String permission, String global);

  /** Same holder rule as {@link #isOnlyActiveHolder}, counted per grant instead of per user. */
  @Query(
      nativeQuery = true,
      value =
          """
            WITH holder_grants AS (
                SELECT rg.id
                  FROM role_grant rg
                  JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
                  JOIN role_permission rp ON rp.role_id = r.id AND rp.permission = :permission
                  JOIN users u ON u.id = rg.user_id
                              AND u.status = :activeStatus
                              AND u.type = :personType
                 WHERE rg.scope_type = :global
                   AND rg.scope_id = :global
                   AND (rg.expires_at IS NULL OR rg.expires_at > :now)
            )
            SELECT EXISTS (SELECT 1 FROM holder_grants WHERE id = :grantId)
               AND NOT EXISTS (SELECT 1 FROM holder_grants WHERE id <> :grantId)
            """)
  boolean isOnlyHolderGrant(
      long grantId,
      String permission,
      String activeStatus,
      String personType,
      String global,
      Instant now);

  @Modifying
  @Query(
      nativeQuery = true,
      value =
          """
            INSERT INTO role_grant_removal (user_id, role_id, removed_at, removed_by)
            SELECT rg.user_id, rg.role_id, :removedAt, :removedBy
              FROM role_grant rg
             WHERE rg.id = :id AND rg.scope_type = :global AND rg.scope_id = :global
            ON CONFLICT (user_id, role_id) DO UPDATE
               SET removed_at = EXCLUDED.removed_at,
                   removed_by = EXCLUDED.removed_by
            """)
  int recordRemoval(long id, String global, Instant removedAt, String removedBy);

  @Query(
      nativeQuery = true,
      value =
          """
            SELECT EXISTS (
                     SELECT 1 FROM role_grant_removal x
                      WHERE x.user_id = :userId AND x.role_id = :roleId)
                OR EXISTS (
                     SELECT 1 FROM role_grant rg
                      WHERE rg.user_id = :userId AND rg.role_id = :roleId
                        AND rg.scope_type = :global AND rg.scope_id = :global
                        AND rg.expires_at <= :now)
            """)
  boolean wasRemoved(Long userId, Long roleId, String global, Instant now);

  @Modifying
  @Query(nativeQuery = true, value = "DELETE FROM role_grant WHERE id = :id")
  int revoke(long id);
}
