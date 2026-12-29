package io.trellis.identity.api;

import io.trellis.common.context.RequestContext;
import java.util.List;

/**
 * Creates the accounts a new server starts with, for the one-shot setup job only. It never changes
 * an account that exists, its password or its grants. A created account is active with a verified
 * address and a temporary password.
 */
public interface FirstAccountProvisioning {
  enum Outcome {
    CREATED,
    ALREADY_EXISTS,
    /** Nothing was created: the temporary password is missing or breaks the registration rules. */
    PASSWORD_REFUSED
  }

  Outcome create(RequestContext ctx, String email, String temporaryPassword, List<String> roles);
}
