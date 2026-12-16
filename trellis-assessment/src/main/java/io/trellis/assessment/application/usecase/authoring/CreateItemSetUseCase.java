package io.trellis.assessment.application.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mapper.ItemSetMapper;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.application.view.ItemSetView;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.model.ItemSetDescription;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates an empty item set owned by the caller. With an {@code Idempotency-Key} a retry returns
 * the stored first result instead of a second set.
 */
@Service
@RequiredArgsConstructor
public class CreateItemSetUseCase {
  static final String AUDIT_ACTION = "item-set.created";

  private final ItemSetRepository itemSetRepository;
  private final ValidationPipeline<ItemSetDescription> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.ITEM_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.ITEM_SET_MANAGE)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ItemSet.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "item-set.create")
  public ItemSetView execute(
      final RequestContext ctx, final ItemSetDescription details, final String idempotencyKey) {
    validationPipeline.validate(ctx, details);

    final Long ownerId =
        ActorIds.userIdOf(ctx.actor()).orElseThrow(AssessmentErrors::ownerRequired);
    final ItemSet created =
        itemSetRepository.create(ItemSet.draft(details, ownerId, clock.instant()));

    return ItemSetMapper.toItemSetView(created);
  }
}
