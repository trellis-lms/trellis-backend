package io.trellis.identity.infrastructure.persistence.authorization;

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
}
