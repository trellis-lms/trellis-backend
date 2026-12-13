package io.trellis.identity.infrastructure.persistence.authorization;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RolePermissionRepository
    extends Repository<RolePermissionEntity, RolePermissionKey> {
  @Query(
      nativeQuery = true,
      value =
          """
            SELECT DISTINCT rp.permission
              FROM role r
              JOIN role_permission rp ON rp.role_id = r.id
             WHERE r.name IN (:roles) AND r.tenant_id IS NULL
            """)
  List<String> forRoles(Set<String> roles);

  @Query(
      nativeQuery = true,
      value =
          """
            SELECT DISTINCT rp.permission
              FROM role_grant rg
              JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
              JOIN role_permission rp ON rp.role_id = rg.role_id
             WHERE rg.subject_type = :subjectType
               AND rg.subject_id = :subjectId
               AND (rg.expires_at IS NULL OR rg.expires_at > :now)
               AND ((rg.scope_type = :global AND rg.scope_id = :global)
                    OR (rg.scope_type = :scopeType AND rg.scope_id = :scopeId))
            """)
  List<String> forSubject(
      String subjectType,
      String subjectId,
      Instant now,
      String global,
      String scopeType,
      String scopeId);

  @Query(nativeQuery = true, value = "SELECT DISTINCT permission FROM role_permission")
  List<String> declaredMappings();
}
