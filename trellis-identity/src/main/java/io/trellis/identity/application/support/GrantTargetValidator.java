package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.GrantResourceLookup;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.platform.security.authz.GrantSubjectType;
import io.trellis.platform.security.jwt.OidcPrincipalIdEncoder;
import java.util.Map;
import lombok.RequiredArgsConstructor;

/** Validates new grants without treating external principals as native accounts. */
@RequiredArgsConstructor
public class GrantTargetValidator {

  private final UserRepository userRepository;

  private final ExternalIdentityRepository externalIdentities;

  private final Map<String, GrantResourceLookup> resourceLookups;

  public void requireValid(
      final GrantSubjectType subjectType, final String subjectId, final ResourceScope scope) {
    if (subjectType == null || subjectId == null) {
      throw invalidSubject();
    }

    switch (subjectType) {
      case USER -> requireUser(subjectId);
      case SERVICE -> {
        if (!OidcPrincipalIdEncoder.isServiceId(subjectId)) {
          throw invalidSubject();
        }
      }
    }

    requireScope(scope);
  }

  private void requireUser(final String subjectId) {
    if (OidcPrincipalIdEncoder.isUserId(subjectId)) {
      return;
    }

    final Long userId;
    try {
      userId = EntityIds.parse(subjectId);
    } catch (IllegalArgumentException malformed) {
      throw invalidSubject();
    }

    if (userRepository.userById(userId).isEmpty()) {
      throw new TrellisException(
          IdentityErrorCode.GRANT_SUBJECT_NOT_FOUND, IdentityMessages.GRANT_SUBJECT_MISSING);
    }

    // The decimal id of an external principal is not a native USER until grants switch to user ids
    // (phase L3 of ADR 0013); accepting it now would store a grant no actor could ever match.
    if (externalIdentities.hasExternalIdentity(userId)) {
      throw invalidSubject();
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
