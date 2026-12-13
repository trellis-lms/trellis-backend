package io.trellis.identity.infrastructure.persistence.authorization;

import io.trellis.identity.domain.authorization.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "role")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoleEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "role_ids")
  @SequenceGenerator(name = "role_ids", sequenceName = "role_id_seq", allocationSize = 1)
  private Long id;

  private String tenantId;
  private String name;
  private String description;
  private Instant createdAt;

  Role toDomain() {
    return new Role(id, tenantId, name, description, createdAt);
  }
}
