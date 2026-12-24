package io.trellis.learningcontent.application.review.support;

import io.trellis.common.id.EntityIds;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Wire card ids of a bulk change; a malformed one names no card and is skipped like a gone one. */
public final class OwnedCardIds {
  private OwnedCardIds() {}

  public static Set<Long> parse(final List<String> ids) {
    final Set<Long> parsed = new LinkedHashSet<>();
    for (final String id : ids) {
      try {
        parsed.add(EntityIds.parse(id));
      } catch (IllegalArgumentException malformed) {
        // Skipped, as a card that is gone or another learner's.
      }
    }
    return parsed;
  }
}
