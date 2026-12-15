package io.trellis.identity.application.port;

import io.trellis.identity.domain.user.UserAdminAction;

/** Persistence boundary of the permanent administrator-action history. */
public interface UserAdminActionRepository {
  void record(UserAdminAction action);
}
