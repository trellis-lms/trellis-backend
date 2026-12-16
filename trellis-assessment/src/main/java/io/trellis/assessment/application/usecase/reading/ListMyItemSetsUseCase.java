package io.trellis.assessment.application.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.port.ItemSetQueries;
import io.trellis.assessment.application.view.ItemSetSummaryView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of the item sets the caller owns, newest first. */
@Service
@RequiredArgsConstructor
public class ListMyItemSetsUseCase {

  private final ItemSetQueries itemSetQueries;

  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(
      anyOf = {AssessmentPermissions.ITEM_SET_READ, AssessmentPermissions.ITEM_SET_MANAGE})
  @Transactional(readOnly = true)
  @Observed(name = "item-set.list")
  public CursorPage<ItemSetSummaryView> execute(
      final RequestContext ctx, final MyItemSetsPageRequest query) {
    // No user id means no account, so no set can be owned: the filter then matches nothing.
    final Long ownerId = ActorIds.userIdOf(ctx.actor()).orElse(null);

    return itemSetQueries.pageOwnedBy(ownerId, query.after(), query.first());
  }
}
