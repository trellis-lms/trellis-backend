package io.trellis.identity.infrastructure.persistence.authorization;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PermissionRepository extends JpaRepository<PermissionEntity, String> {
  /** System roles only ({@code tenant_id IS NULL}), like every other role query. */
  @Query(
      nativeQuery = true,
      value =
          """
      SELECT p.code AS code, p.module AS module, COUNT(r.id) AS "roleCount"
        FROM permission p
        LEFT JOIN role_permission rp ON rp.permission = p.code
        LEFT JOIN role r ON r.id = rp.role_id AND r.tenant_id IS NULL
       GROUP BY p.code, p.module
       ORDER BY p.module, p.code
      """)
  List<PermissionRoleCount> listWithRoleCounts();

  interface PermissionRoleCount {
    String getCode();

    String getModule();

    long getRoleCount();
  }
}
