package io.trellis.assessment.application.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mapper.ItemSetMapper;
import io.trellis.assessment.application.port.ItemQueries;
import io.trellis.assessment.application.support.ItemSetLoader;
import io.trellis.assessment.application.view.ItemSetWithItemsView;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads one item set with its items and their keys: the owner editing their own set, the only
 * reader there is until sharing. A set the caller does not own answers 404, never 403.
 */
@Service
@RequiredArgsConstructor
public class GetItemSetUseCase {

  private final ItemSetLoader itemSetLoader;
  private final ItemQueries itemQueries;

  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(
      anyOf = {AssessmentPermissions.ITEM_SET_READ, AssessmentPermissions.ITEM_SET_MANAGE})
  @Transactional(readOnly = true)
  @Observed(name = "item-set.get")
  public ItemSetWithItemsView execute(final RequestContext ctx, final String id) {
    final ItemSet itemSet = itemSetLoader.requireOwnedItemSet(ctx, id);

    return ItemSetMapper.toItemSetWithItemsView(
        itemSet, itemQueries.itemsWithAnswerKeys(itemSet.id()));
  }
}
