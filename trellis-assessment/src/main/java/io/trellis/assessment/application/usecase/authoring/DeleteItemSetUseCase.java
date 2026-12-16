package io.trellis.assessment.application.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.application.support.ItemSetLoader;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes an item set and its items. A draft has no readers yet, so it is removed for good; the
 * audit row remains. Once published versions exist (TL-28) deleting a set must be revisited.
 */
@Service
@RequiredArgsConstructor
public class DeleteItemSetUseCase {
  static final String AUDIT_ACTION = "item-set.deleted";

  private final ItemSetRepository itemSetRepository;
  private final ItemSetLoader itemSetLoader;

  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ItemSet.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "item-set.delete")
  public void execute(final RequestContext ctx, final String id, final long expectedVersion) {
    final ItemSet current = itemSetLoader.requireOwnedItemSet(ctx, id);
    if (current.version() != expectedVersion) {
      throw AssessmentErrors.itemSetVersionMismatch(id, current.version(), expectedVersion);
    }

    itemSetRepository.delete(current.id(), expectedVersion);
  }
}
