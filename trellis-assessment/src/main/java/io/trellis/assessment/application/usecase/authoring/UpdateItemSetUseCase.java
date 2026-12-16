package io.trellis.assessment.application.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mapper.ItemSetMapper;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.application.support.ItemSetLoader;
import io.trellis.assessment.application.view.ItemSetView;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.model.ItemSetDescription;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Edits the details of an item set the client has read, refusing if it moved underneath them. */
@Service
@RequiredArgsConstructor
public class UpdateItemSetUseCase {
  static final String AUDIT_ACTION = "item-set.updated";

  private final ItemSetRepository itemSetRepository;
  private final ItemSetLoader itemSetLoader;
  private final ValidationPipeline<ItemSetDescription> validationPipeline;
  private final Clock clock;

  /**
   * @param expectedVersion the version the client edited (from {@code If-Match}); a different
   *     current version is 412, a concurrent writer between our read and write is 409
   */
  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ItemSet.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "item-set.update")
  public ItemSetView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final ItemSetDescription details) {
    final ItemSet current = itemSetLoader.requireOwnedItemSet(ctx, id);
    if (current.version() != expectedVersion) {
      throw AssessmentErrors.itemSetVersionMismatch(id, current.version(), expectedVersion);
    }

    validationPipeline.validate(ctx, details);

    final ItemSet updated = current.edit(details, clock.instant());
    itemSetRepository.update(updated);

    return ItemSetMapper.toItemSetView(updated);
  }
}
