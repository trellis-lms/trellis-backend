package io.trellis.identity.infrastructure.persistence.authorization;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "role_permission")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RolePermissionEntity {
  @EmbeddedId private RolePermissionKey id;
}
