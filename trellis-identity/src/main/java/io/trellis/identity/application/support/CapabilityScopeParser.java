package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.error.IdentityMessages;
import java.util.Set;
import lombok.RequiredArgsConstructor;

/** Accepts registered entity scopes without disclosing whether a private resource exists. */
@RequiredArgsConstructor
public final class CapabilityScopeParser {
  private final Set<String> resourceTypes;

  public ResourceScope parse(final String value) {
    if (value == null) {
      throw invalidScope();
    }
    final int separator = value.indexOf(ResourceScope.SEPARATOR);
    if (separator < 1) {
      throw invalidScope();
    }
    final String type = value.substring(0, separator);
    final String id = value.substring(separator + ResourceScope.SEPARATOR.length());
    if (!resourceTypes.contains(type)) {
      throw invalidScope();
    }
    try {
      EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw invalidScope();
    }
    return ResourceScope.of(type, id);
  }

  private static TrellisException invalidScope() {
    return new TrellisException(
        IdentityErrorCode.INVALID_GRANT_SCOPE, IdentityMessages.CAPABILITY_SCOPE_INVALID);
  }
}
