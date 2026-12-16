package io.trellis.assessment.application.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mapper.ItemSetMapper;
import io.trellis.assessment.application.port.ItemRepository;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.application.support.ItemSetLoader;
import io.trellis.assessment.application.view.ItemSetWithItemsView;
import io.trellis.assessment.domain.model.Item;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.policy.ItemPositions;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.Violations;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Puts the items of a set in the order the client sends, as one statement. */
@Service
@RequiredArgsConstructor
public class ReorderItemsUseCase {
  static final String AUDIT_ACTION = "item-set.items-reordered";

  private final ItemRepository itemRepository;
  private final ItemSetRepository itemSetRepository;
  private final ItemSetLoader itemSetLoader;
  private final Clock clock;

  /**
   * @param expectedVersion the version of the set the client ordered (from {@code If-Match}): a
   *     reorder is only meaningful against the list the client saw
   * @param orderedItemIds every item id of the set, once each, in the new order
   */
  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ItemSet.AGGREGATE_TYPE,
      aggregateId = "#itemSetId")
  @Observed(name = "item-set.items-reorder")
  public ItemSetWithItemsView execute(
      final RequestContext ctx,
      final String itemSetId,
      final long expectedVersion,
      final List<String> orderedItemIds) {
    final ItemSet itemSet = itemSetLoader.requireOwnedItemSet(ctx, itemSetId);
    if (itemSet.version() != expectedVersion) {
      throw AssessmentErrors.itemSetVersionMismatch(itemSetId, itemSet.version(), expectedVersion);
    }

    final List<Item> current = itemRepository.findAllByItemSet(itemSet.id());
    final List<Long> requested = parse(orderedItemIds);
    final Violations violations = new Violations();
    ItemPositions.reportMissingOrRepeatedItems(
        current.stream().map(Item::id).toList(), requested, violations);
    violations.throwIfAny();

    itemRepository.reorder(itemSet.id(), requested);
    final ItemSet itemsChanged = itemSet.itemsChanged(clock.instant());
    itemSetRepository.recordItemsChanged(itemsChanged);

    return ItemSetMapper.toItemSetWithItemsView(
        itemsChanged,
        inOrder(current, requested).stream().map(ItemSetMapper::toItemWithAnswerKeyView).toList());
  }

  /** An id that is not a number cannot name an item, so it makes the order wrong, not the call. */
  private static List<Long> parse(final List<String> ids) {
    final List<Long> parsed = new ArrayList<>();
    for (final String id : ids) {
      try {
        parsed.add(EntityIds.parse(id));
      } catch (IllegalArgumentException notAnId) {
        final Violations violations = new Violations();
        violations.add(
            AssessmentMessages.Fields.ITEM_IDS,
            AssessmentViolationCodes.INVALID_ID,
            AssessmentMessages.ID_NOT_CANONICAL.formatted(AssessmentMessages.Fields.ITEM_IDS));
        violations.throwIfAny();
      }
    }
    return parsed;
  }

  private static List<Item> inOrder(final List<Item> current, final List<Long> requested) {
    final Map<Long, Item> byId = new HashMap<>();
    current.forEach(item -> byId.put(item.id(), item));

    final List<Item> ordered = new ArrayList<>();
    for (int index = 0; index < requested.size(); index++) {
      ordered.add(byId.get(requested.get(index)).atPosition(index + 1));
    }
    return ordered;
  }
}
