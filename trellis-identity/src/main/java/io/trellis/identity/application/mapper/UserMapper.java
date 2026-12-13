package io.trellis.identity.application.mapper;

import io.trellis.common.context.Actor;
import io.trellis.identity.application.view.AuthenticatedUser;
import java.util.List;

/** Maps the resolved caller to its public projection. */
public final class UserMapper {
  private UserMapper() {}

  public static AuthenticatedUser toAuthenticatedUser(
      final Actor actor,
      final String email,
      final String displayName,
      final List<String> permissions) {
    return new AuthenticatedUser(actor.id(), email, displayName, permissions);
  }
}
