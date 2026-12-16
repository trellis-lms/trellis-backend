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
import io.trellis.common.aop.Idempotent;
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

/** Appends an item to the end of an item set the caller owns. */
@Service
@RequiredArgsConstructor
public class AddItemUseCase {
  static final String AUDIT_ACTION = "item-set.item-added";

  /** Bounds the one query that reads a set with all its items. */
  public static final int MAX_ITEMS = 200;

  private final ItemRepository itemRepository;
  private final ItemSetRepository itemSetRepository;
  private final ItemSetLoader itemSetLoader;
  private final ValidationPipeline<SubmittedItem> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #itemSetId + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ItemSet.AGGREGATE_TYPE,
      aggregateId = "#itemSetId")
  @Observed(name = "item-set.item-add")
  public ItemWithAnswerKeyView execute(
      final RequestContext ctx,
      final String itemSetId,
      final SubmittedItem input,
      final String idempotencyKey) {
    final ItemSet itemSet = itemSetLoader.requireOwnedItemSet(ctx, itemSetId);
    validationPipeline.validate(ctx, input);

    if (itemRepository.countByItemSet(itemSet.id()) >= MAX_ITEMS) {
      throw AssessmentErrors.itemSetFull(itemSetId, MAX_ITEMS);
    }

    final Instant now = clock.instant();
    final Item created =
        itemRepository.create(
            Item.draft(
                itemSet.id(),
                itemRepository.positionAfterLastItem(itemSet.id()),
                ItemDefinition.from(input),
                now));
    // A writer that read the same set version loses here, so two appends never share a position.
    itemSetRepository.recordItemsChanged(itemSet.itemsChanged(now));

    return ItemSetMapper.toItemWithAnswerKeyView(created);
  }
}
