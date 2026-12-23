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
               AND NOT EXISTS (
                   SELECT 1 FROM role_permission w
                    WHERE w.role_id = r.id
                      AND w.permission = ANY (string_to_array(CAST(:withheld AS text), ',')))
            """)
  List<String> forRoles(Set<String> roles, String withheld);

  @Query(
      nativeQuery = true,
      value =
          """
            SELECT DISTINCT rp.permission
              FROM role_grant rg
              JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
              JOIN role_permission rp ON rp.role_id = rg.role_id
             WHERE rg.user_id = :userId
               AND (rg.expires_at IS NULL OR rg.expires_at > :now)
               AND ((rg.scope_type = :global AND rg.scope_id = :global)
                    OR (rg.scope_type = :scopeType AND rg.scope_id = :scopeId))
               AND NOT EXISTS (
                   SELECT 1 FROM role_permission w
                    WHERE w.role_id = r.id
                      AND w.permission = ANY (string_to_array(CAST(:withheld AS text), ',')))
            """)
  List<String> forSubject(
      Long userId, Instant now, String global, String scopeType, String scopeId, String withheld);

  @Query(nativeQuery = true, value = "SELECT DISTINCT permission FROM role_permission")
  List<String> declaredMappings();
}
