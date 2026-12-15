package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.GrantResourceLookup;
import java.util.Map;
import lombok.RequiredArgsConstructor;

/**
 * The resource types that can be previewed, each registered by the module that owns it through its
 * {@link GrantResourceLookup}. Identity never names a course: it only asks the registered lookup
 * which permission starts a preview and whether the resource exists.
 */
@RequiredArgsConstructor
public final class PreviewScopes {
  private final Map<String, GrantResourceLookup> lookupsByScopeType;

  /**
   * @throws TrellisException {@code PREVIEW_SCOPE_INVALID} for an unregistered or non-previewable
   *     type, or an id that is not a canonical entity id
   */
  public PreviewTarget resolve(final String resourceType, final String resourceId) {
    final GrantResourceLookup lookup =
        resourceType == null ? null : lookupsByScopeType.get(resourceType);
    if (lookup == null || resourceId == null) {
      throw IdentityErrors.previewScopeInvalid();
    }
    try {
      EntityIds.parse(resourceId);
    } catch (IllegalArgumentException malformed) {
      throw IdentityErrors.previewScopeInvalid();
    }

    final String permission =
        lookup.previewPermission().orElseThrow(IdentityErrors::previewScopeInvalid);
    return new PreviewTarget(
        ResourceScope.of(resourceType, resourceId),
        PermissionRequirement.anyOf(permission),
        lookup);
  }

  /** A validated scope with the requirement that starts a preview of it. */
  public record PreviewTarget(
      ResourceScope scope, PermissionRequirement requirement, GrantResourceLookup lookup) {

    public boolean exists() {
      return lookup.exists(scope.id());
    }
  }
}
