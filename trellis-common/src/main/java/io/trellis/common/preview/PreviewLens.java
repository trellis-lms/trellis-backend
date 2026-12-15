package io.trellis.common.preview;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.validation.Checks;

/**
 * An audience preview in force for one request: the caller keeps their identity but is authorized
 * as the intersection of what they hold and what the audience holds, at one resource only. A lens
 * can narrow a request, never widen it.
 *
 * @param id the preview session id
 * @param audience whom the caller is looking as
 * @param scope the one resource the lens covers; every other scope is denied
 * @param contentVersion which version of the content the audience sees
 */
public record PreviewLens(
    Long id, PreviewAudience audience, ResourceScope scope, PreviewContentVersion contentVersion) {

  public PreviewLens {
    Checks.notNull(id, CommonMessages.Fields.ID);
    Checks.notNull(audience, CommonMessages.Fields.AUDIENCE);
    Checks.notNull(scope, CommonMessages.Fields.SCOPE);
    Checks.notNull(contentVersion, CommonMessages.Fields.CONTENT_VERSION);
  }

  /**
   * Audit actions that start with this prefix may be recorded under a lens: they are the preview's
   * own lifecycle, which has to stay possible so a preview can always be ended.
   */
  public static final String LIFECYCLE_AUDIT_PREFIX = "preview.";
}
