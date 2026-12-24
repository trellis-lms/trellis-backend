package io.trellis.assessment.domain.attempt.model;

import java.util.List;
import java.util.Map;

/**
 * The order one attempt shows its paper in, chosen once at start. Null means the paper's own order.
 *
 * @param questions question revision ids, section by section
 * @param options option ids by question revision id
 */
public record AttemptOrder(List<String> questions, Map<String, List<String>> options) {
  public static final AttemptOrder AS_WRITTEN = new AttemptOrder(null, null);
}
