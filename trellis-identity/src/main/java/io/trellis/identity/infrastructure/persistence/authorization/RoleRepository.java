package io.trellis.identity.infrastructure.persistence.authorization;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RoleRepository extends Repository<RoleEntity, Long> {
  @Query(
      nativeQuery = true,
      value =
          """
            SELECT r.* FROM role r WHERE r.name = :name AND r.tenant_id IS NULL
            """)
  Optional<RoleEntity> systemRole(String name);

  @Query(
      nativeQuery = true,
      value = "SELECT r.id FROM role r WHERE r.name = :name AND r.tenant_id IS NULL")
  Optional<Long> systemRoleId(String name);

  /**
   * Locks, in id order, every system role that carries the permission. Roles are defined by
   * migrations and never deleted, so while anyone holds the permission these rows exist and make a
   * stable mutex for "who holds it" decisions. The fixed order keeps two lockers from deadlocking.
   */
  @Query(
      nativeQuery = true,
      value =
          """
            SELECT r.*
              FROM role r
             WHERE r.tenant_id IS NULL
               AND r.id IN (SELECT rp.role_id FROM role_permission rp WHERE rp.permission = :permission)
             ORDER BY r.id
               FOR UPDATE
            """)
  List<RoleEntity> lockCarrying(String permission);
}
