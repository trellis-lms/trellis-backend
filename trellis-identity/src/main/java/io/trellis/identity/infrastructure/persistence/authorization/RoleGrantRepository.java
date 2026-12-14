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
                   (subject_type, subject_id, role_id, scope_type, scope_id, granted_at, granted_by, expires_at)
            VALUES (:subjectType, :subjectId, :roleId, :scopeType, :scopeId, :grantedAt, :grantedBy, :expiresAt)
            ON CONFLICT (subject_type, subject_id, role_id, scope_type, scope_id) DO UPDATE
               SET granted_at = EXCLUDED.granted_at,
                   granted_by = EXCLUDED.granted_by,
                   expires_at = EXCLUDED.expires_at
            RETURNING id
            """)
  long upsert(
      String subjectType,
      String subjectId,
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
             WHERE rg.subject_type = :subjectType
               AND rg.subject_id = :subjectId
               AND rg.scope_type = :scopeType
               AND rg.scope_id = :scopeId
               AND (rg.expires_at IS NULL OR rg.expires_at > :now)
            """)
  Set<String> rolesAtScope(
      String subjectType, String subjectId, String scopeType, String scopeId, Instant now);

  @Modifying
  @Query(nativeQuery = true, value = "DELETE FROM role_grant WHERE id = :id")
  int revoke(long id);
}
