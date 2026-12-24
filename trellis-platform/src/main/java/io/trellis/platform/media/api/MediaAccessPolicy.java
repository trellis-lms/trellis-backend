package io.trellis.platform.media.api;

import io.trellis.common.context.RequestContext;
import java.util.List;

/**
 * Lets a module open a picture to someone other than its owner, such as a student who sits an exam
 * that shows it. A picture nobody's policy opens stays visible to its owner only, and everyone else
 * gets 404, as for an unknown id.
 */
public interface MediaAccessPolicy {

  /** Whether the caller may see a picture used in {@code references}, which are all its uses. */
  boolean canRead(RequestContext ctx, List<MediaReference> references);
}
