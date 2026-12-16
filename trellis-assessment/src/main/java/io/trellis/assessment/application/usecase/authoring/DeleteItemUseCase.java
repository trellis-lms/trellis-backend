package io.trellis.assessment.application.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.port.ItemRepository;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.application.support.ItemSetLoader;
import io.trellis.assessment.domain.model.Item;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Removes one item. The positions of the others are left as they are: they only order. */
@Service
@RequiredArgsConstructor
public class DeleteItemUseCase {
  static final String AUDIT_ACTION = "item-set.item-deleted";

  private final ItemRepository itemRepository;
  private final ItemSetRepository itemSetRepository;
  private final ItemSetLoader itemSetLoader;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ItemSet.AGGREGATE_TYPE,
      aggregateId = "#itemSetId")
  @Observed(name = "item-set.item-delete")
  public void execute(
      final RequestContext ctx,
      final String itemSetId,
      final String itemId,
      final long expectedVersion) {
    final ItemSet itemSet = itemSetLoader.requireOwnedItemSet(ctx, itemSetId);
    final Item current = itemSetLoader.requireItemOf(itemSet, itemId);
    if (current.version() != expectedVersion) {
      throw AssessmentErrors.itemVersionMismatch(itemId, current.version(), expectedVersion);
    }

    itemRepository.delete(itemSet.id(), current.id(), expectedVersion);
    itemSetRepository.recordItemsChanged(itemSet.itemsChanged(clock.instant()));
  }
}
