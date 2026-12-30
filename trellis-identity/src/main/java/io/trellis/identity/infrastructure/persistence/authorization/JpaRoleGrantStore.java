package io.trellis.identity.infrastructure.persistence.authorization;

import io.trellis.common.error.NotFoundException;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.Permission;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.identity.application.port.RoleGrantFilter;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.support.GrantSubjectTypes;
import io.trellis.identity.domain.authorization.Role;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import io.trellis.platform.security.authz.DeclaredPermissions;
import io.trellis.platform.security.authz.GrantSubject;
import io.trellis.platform.security.authz.GrantSubjectType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import org.springframework.transaction.annotation.Transactional;

/** PostgreSQL implementation of the role mapping and scoped-grant store. */
@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class JpaRoleGrantStore implements RoleGrantStore {
  private static final String ROLE_MAPPING_SOURCE = "role_permission";
  private static final String PAGE_SELECT =
      """
            SELECT rg.*, r.name AS role_name, u.type AS user_type
              FROM role_grant rg
              JOIN role r ON r.id = rg.role_id
              JOIN users u ON u.id = rg.user_id
             WHERE TRUE
            """;
  private static final String SUBJECT_TYPE_IS = "u.type = :subjectType";
  private static final String USER_ID_IS = "rg.user_id = :userId";
  private static final String ROLE_IS = "r.name = :role";
  private static final String SCOPE_TYPE_IS = "rg.scope_type = :scopeType";
  private static final String SCOPE_ID_IS = "rg.scope_id = :scopeId";
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(SortKey.of("rg.id", KeyType.LONG));

  @PersistenceContext private EntityManager entities;
  private final RoleRepository roles;
  private final RolePermissionRepository mappings;
  private final RoleGrantRepository grants;
  private final CursorCodec cursors;
  private final PermissionRegistry permissionRegistry;

  @Override
  public Set<Permission> permissionsForRoles(final Set<String> roles, final Set<String> withheld) {
    if (roles.isEmpty()) {
      return Set.of();
    }
    return permissions(mappings.forRoles(roles, String.join(",", withheld)));
  }

  @Override
  public Set<Permission> permissionsForSubject(
      final GrantSubject subject, final ResourceScope scope, final Set<String> withheld) {
    return permissions(
        mappings.forSubject(
            subject.userId(),
            subject.asOf(),
            ResourceScope.GLOBAL,
            scope.type(),
            scope.id(),
            String.join(",", withheld)));
  }

  @Override
  public Set<String> rolesAtScope(final GrantSubject subject, final ResourceScope scope) {
    return grants.rolesAtScope(subject.userId(), scope.type(), scope.id(), subject.asOf());
  }

  @Override
  @Transactional
  public RoleGrant grant(
      final Long userId,
      final GrantSubjectType subjectType,
      final String role,
      final ResourceScope scope,
      final Instant grantedAt,
      final String grantedBy,
      final Instant expiresAt) {
    final Long roleId = roleIdByName(role);
    final long id =
        grants.upsert(userId, roleId, scope.type(), scope.id(), grantedAt, grantedBy, expiresAt);
    return new RoleGrant(id, subjectType, userId, role, scope, grantedAt, grantedBy, expiresAt);
  }

  /**
   * A grant names a role the way a token does - by name - so an unknown name is a caller mistake,
   * not a row to create silently. Roles are defined by migrations, never by granting one.
   */
  private Long roleIdByName(final String role) {
    return roles
        .systemRole(role)
        .map(RoleEntity::toDomain)
        .map(Role::id)
        .orElseThrow(
            () -> new NotFoundException(IdentityMessages.ROLE_NOT_DEFINED.formatted(role)));
  }

  @Override
  @Transactional
  public boolean revoke(final long id) {
    return grants.revoke(id) == 1;
  }

  @Override
  @Transactional
  public void recordRemoval(final long grantId, final Instant removedAt, final String removedBy) {
    grants.recordRemoval(grantId, ResourceScope.GLOBAL, removedAt, removedBy);
  }

  @Override
  public boolean wasRemoved(final Long userId, final String role, final Instant asOf) {
    return grants.wasRemoved(userId, roleIdByName(role), ResourceScope.GLOBAL, asOf);
  }

  @Override
  public CursorPage<RoleGrant> page(
      final RoleGrantFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select = select(filter).seek(KEYSET, cursor, limit);
    final var query = entities.createNativeQuery(select.sql(), RoleGrantEntity.WITH_ROLE_NAME);
    select.parameters().forEach(query::setParameter);
    final List<?> results = query.getResultList();
    final List<RoleGrant> rows =
        results.stream()
            .map(Object[].class::cast)
            .map(
                row ->
                    ((RoleGrantEntity) row[0])
                        .toDomain(
                            (String) row[1],
                            GrantSubjectTypes.of(UserType.valueOf((String) row[2]))))
            .toList();

    return KEYSET.page(rows, limit, grant -> List.of(grant.id()), cursors);
  }

  private static FilteredSelect select(final RoleGrantFilter filter) {
    return FilteredSelect.from(PAGE_SELECT)
        .andIfPresent(SUBJECT_TYPE_IS, "subjectType", filter.subjectType(), GrantSubjectType::name)
        .andIfPresent(USER_ID_IS, "userId", filter.userId(), Function.identity())
        .andIfPresent(ROLE_IS, "role", filter.role())
        .andIfPresent(SCOPE_TYPE_IS, "scopeType", filter.scopeType())
        .andIfPresent(SCOPE_ID_IS, "scopeId", filter.scopeId());
  }

  private Set<Permission> permissions(final List<String> values) {
    return DeclaredPermissions.parse(values, permissionRegistry, ROLE_MAPPING_SOURCE);
  }
}
