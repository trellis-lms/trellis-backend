package io.trellis.assessment.application.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mapper.ItemSetMapper;
import io.trellis.assessment.application.port.ItemRepository;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.application.support.ItemSetLoader;
import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import io.trellis.assessment.domain.model.Item;
import io.trellis.assessment.domain.model.ItemDefinition;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.model.SubmittedItem;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Replaces an item the client has read, refusing if it moved underneath them. */
@Service
@RequiredArgsConstructor
public class UpdateItemUseCase {
  static final String AUDIT_ACTION = "item-set.item-updated";

  private final ItemRepository itemRepository;
  private final ItemSetRepository itemSetRepository;
  private final ItemSetLoader itemSetLoader;
  private final ValidationPipeline<SubmittedItem> validationPipeline;
  private final Clock clock;

  /**
   * @param expectedVersion the version of the item the client edited (from {@code If-Match})
   */
  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ItemSet.AGGREGATE_TYPE,
      aggregateId = "#itemSetId")
  @Observed(name = "item-set.item-update")
  public ItemWithAnswerKeyView execute(
      final RequestContext ctx,
      final String itemSetId,
      final String itemId,
      final long expectedVersion,
      final SubmittedItem input) {
    final ItemSet itemSet = itemSetLoader.requireOwnedItemSet(ctx, itemSetId);
    final Item current = itemSetLoader.requireItemOf(itemSet, itemId);
    if (current.version() != expectedVersion) {
      throw AssessmentErrors.itemVersionMismatch(itemId, current.version(), expectedVersion);
    }

    validationPipeline.validate(ctx, input);

    final Instant now = clock.instant();
    final Item updated = current.edit(ItemDefinition.from(input), now);
    itemRepository.update(updated);
    itemSetRepository.recordItemsChanged(itemSet.itemsChanged(now));

    return ItemSetMapper.toItemWithAnswerKeyView(updated);
  }
}
