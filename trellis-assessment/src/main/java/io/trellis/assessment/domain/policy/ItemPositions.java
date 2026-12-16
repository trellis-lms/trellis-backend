package io.trellis.assessment.domain.policy;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.common.validation.Violations;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The rule of a reorder: the new order lists every item the set holds, once each. */
public final class ItemPositions {
  private ItemPositions() {}

  public static void reportMissingOrRepeatedItems(
      final List<Long> currentIds, final List<Long> requestedIds, final Violations violations) {
    final Set<Long> distinct = new HashSet<>(requestedIds);
    final boolean sameItems =
        requestedIds.size() == currentIds.size()
            && distinct.size() == requestedIds.size()
            && distinct.containsAll(currentIds);

    violations.check(
        sameItems,
        AssessmentMessages.Fields.ITEM_IDS,
        AssessmentViolationCodes.ORDER_MISMATCH,
        AssessmentMessages.ORDER_MISMATCH.formatted(AssessmentMessages.Fields.ITEM_IDS));
  }
}
