package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.GrantResourceLookup;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.domain.user.User;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;

/**
 * Validates new grants. The database does not check that a user id names a row (ADR 0013), so this
 * is the guard: the user must exist and, when a type is stated, be of that type.
 */
@RequiredArgsConstructor
public class GrantTargetValidator {

  private final UserRepository userRepository;

  private final Map<String, GrantResourceLookup> resourceLookups;

  private final RoleGrantStore roleGrantStore;

  private final Set<String> serviceOnlyPermissions;

  /** Parses a wire subject id; anything but a canonical decimal id is an invalid subject. */
  public Long parseSubjectId(final String subjectId) {
    try {
      return EntityIds.parse(subjectId);
    } catch (IllegalArgumentException malformed) {
      throw invalidSubject();
    }
  }

  /**
   * @param subjectType the type the caller states, or null when the caller does not state one (a
   *     lifecycle grant to the creator of a resource)
   * @return the holder's subject type, derived from the loaded user
   */
  public GrantSubjectType requireValid(
      final GrantSubjectType subjectType, final Long userId, final ResourceScope scope) {
    if (userId == null) {
      throw invalidSubject();
    }

    final User user =
        userRepository
            .userById(userId)
            .orElseThrow(
                () ->
                    new TrellisException(
                        IdentityErrorCode.GRANT_SUBJECT_NOT_FOUND,
                        IdentityMessages.GRANT_SUBJECT_MISSING));
    final GrantSubjectType holderType = GrantSubjectTypes.of(user.type());
    if (subjectType != null && subjectType != holderType) {
      throw invalidSubject();
    }

    requireScope(scope);
    return holderType;
  }

  /** Refuses a person any role that carries a service-only permission. */
  public void requireRoleAllowed(final String role, final GrantSubjectType holderType) {
    if (holderType == GrantSubjectType.SERVICE) {
      return;
    }

    final boolean serviceOnly =
        roleGrantStore.permissionsForRoles(Set.of(role)).stream()
            .anyMatch(permission -> serviceOnlyPermissions.contains(permission.value()));
    if (serviceOnly) {
      throw new TrellisException(
          IdentityErrorCode.INVALID_GRANT_SUBJECT, IdentityMessages.GRANT_ROLE_SERVICE_ONLY);
    }
  }

  private void requireScope(final ResourceScope scope) {
    if (ResourceScope.global().equals(scope)) {
      return;
    }

    if (scope == null
        || ResourceScope.GLOBAL.equals(scope.type())
        || ResourceScope.GLOBAL.equals(scope.id())) {
      throw invalidScope();
    }

    final GrantResourceLookup resourceLookup = resourceLookups.get(scope.type());
    if (resourceLookup == null) {
      throw invalidScope();
    }

    if (!resourceLookup.exists(scope.id())) {
      throw new TrellisException(
          IdentityErrorCode.GRANT_RESOURCE_NOT_FOUND, IdentityMessages.GRANT_RESOURCE_MISSING);
    }
  }

  private TrellisException invalidSubject() {
    return new TrellisException(
        IdentityErrorCode.INVALID_GRANT_SUBJECT, IdentityMessages.GRANT_SUBJECT_INVALID);
  }

  private TrellisException invalidScope() {
    return new TrellisException(
        IdentityErrorCode.INVALID_GRANT_SCOPE, IdentityMessages.GRANT_SCOPE_INVALID);
  }
}
