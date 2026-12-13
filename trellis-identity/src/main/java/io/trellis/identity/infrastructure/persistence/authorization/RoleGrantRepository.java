package io.trellis.identity.infrastructure.persistence.authorization;

import java.time.Instant;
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

  @Modifying
  @Query(nativeQuery = true, value = "DELETE FROM role_grant WHERE id = :id")
  int revoke(long id);
}
