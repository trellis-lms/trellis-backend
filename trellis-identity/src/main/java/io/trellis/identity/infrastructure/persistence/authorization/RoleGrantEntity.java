package io.trellis.identity.infrastructure.persistence.authorization;

import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.platform.security.authz.GrantSubjectType;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityResult;
import jakarta.persistence.Id;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "role_grant")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SqlResultSetMapping(
    name = RoleGrantEntity.WITH_ROLE_NAME,
    entities = @EntityResult(entityClass = RoleGrantEntity.class),
    columns = {
      @ColumnResult(name = "role_name", type = String.class),
      @ColumnResult(name = "user_type", type = String.class)
    })
public class RoleGrantEntity {
  static final String WITH_ROLE_NAME = "RoleGrantWithRoleName";
  @Id private Long id;

  private Long userId;
  private Long roleId;
  private String scopeType;
  private String scopeId;
  private Instant grantedAt;
  private String grantedBy;
  private Instant expiresAt;

  RoleGrant toDomain(String roleName, GrantSubjectType subjectType) {
    return new RoleGrant(
        id,
        subjectType,
        userId,
        roleName,
        ResourceScope.of(scopeType, scopeId),
        grantedAt,
        grantedBy,
        expiresAt);
  }
}
