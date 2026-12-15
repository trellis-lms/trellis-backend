package io.trellis.identity.application.support;

import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.authz.GrantSubjectType;

/**
 * The one mapping from a stored user type to the subject type a grant states. The platform owns
 * {@link GrantSubjectType} and cannot see identity's {@link UserType}, so the bridge lives here,
 * and an exhaustive switch makes a new user type a compile error instead of a runtime mismatch.
 */
public final class GrantSubjectTypes {

  private GrantSubjectTypes() {}

  public static GrantSubjectType of(final UserType type) {
    return switch (type) {
      case USER -> GrantSubjectType.USER;
      case SERVICE -> GrantSubjectType.SERVICE;
    };
  }
}
