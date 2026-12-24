package io.trellis.learningcontent.domain.review.policy;

import java.util.ArrayList;
import java.util.List;

/**
 * Mixes the day's new cards into the due ones: one new card after every {@link
 * ReviewLimits#NEW_CARD_EVERY} due cards, the rest at the end. The lists come in their own order
 * (learning, then reviews most overdue first; new cards oldest first).
 */
public final class ReviewQueuePlan {
  private ReviewQueuePlan() {}

  public static <T> List<T> mix(final List<T> due, final List<T> fresh) {
    final List<T> queue = new ArrayList<>(due.size() + fresh.size());
    int next = 0;
    for (int index = 0; index < due.size(); index++) {
      queue.add(due.get(index));
      if ((index + 1) % ReviewLimits.NEW_CARD_EVERY == 0 && next < fresh.size()) {
        queue.add(fresh.get(next));
        next++;
      }
    }
    queue.addAll(fresh.subList(next, fresh.size()));
    return queue;
  }
}
