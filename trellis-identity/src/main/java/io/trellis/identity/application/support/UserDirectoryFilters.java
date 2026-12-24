package io.trellis.identity.application.support;

import io.trellis.common.validation.FilterValues;
import io.trellis.identity.api.dto.UserDirectoryParams;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserDirectoryFilter;
import io.trellis.identity.application.usecase.useradmin.ListUsersQuery;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Turns the text of a user-list request into a filter, or one 400 naming every bad parameter. */
@Component
@RequiredArgsConstructor
public class UserDirectoryFilters {
  private final UserAdminQueries queries;

  public UserDirectoryFilter of(final ListUsersQuery query) {
    final FilterValues values = new FilterValues();
    final String prefix = values.text(UserDirectoryParams.SEARCH, query.q());
    final UserStatus status =
        values.oneOf(UserDirectoryParams.STATUS, query.status(), UserStatus.class);
    final UserType type = values.oneOf(UserDirectoryParams.TYPE, query.type(), UserType.class);
    final Long roleId = knownRoleId(values, query.role());

    final Instant createdFrom =
        values.instant(UserDirectoryParams.CREATED_FROM, query.createdFrom());
    final Instant createdTo = values.instant(UserDirectoryParams.CREATED_TO, query.createdTo());
    values.range(
        UserDirectoryParams.CREATED_FROM, createdFrom, UserDirectoryParams.CREATED_TO, createdTo);

    final Instant signInFrom =
        values.instant(UserDirectoryParams.LAST_SIGN_IN_FROM, query.lastSignInFrom());
    final Instant signInTo =
        values.instant(UserDirectoryParams.LAST_SIGN_IN_TO, query.lastSignInTo());
    values.range(
        UserDirectoryParams.LAST_SIGN_IN_FROM,
        signInFrom,
        UserDirectoryParams.LAST_SIGN_IN_TO,
        signInTo);

    final boolean neverSignedIn =
        values.flag(UserDirectoryParams.NEVER_SIGNED_IN, query.neverSignedIn());
    if (neverSignedIn && (signInFrom != null || signInTo != null)) {
      values.reject(
          UserDirectoryParams.NEVER_SIGNED_IN, IdentityMessages.NEVER_SIGNED_IN_WITH_RANGE);
    }
    values.throwIfAny();

    return new UserDirectoryFilter(
        prefix, status, type, roleId, createdFrom, createdTo, signInFrom, signInTo, neverSignedIn);
  }

  private Long knownRoleId(final FilterValues values, final String raw) {
    final String name = values.text(UserDirectoryParams.ROLE, raw);
    if (name == null) {
      return null;
    }

    final Long roleId = queries.systemRoleId(name).orElse(null);
    if (roleId == null) {
      values.reject(UserDirectoryParams.ROLE, IdentityMessages.ROLE_FILTER_UNKNOWN);
    }
    return roleId;
  }
}
