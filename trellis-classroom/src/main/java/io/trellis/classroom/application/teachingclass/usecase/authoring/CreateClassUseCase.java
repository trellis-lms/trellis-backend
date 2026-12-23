package io.trellis.classroom.application.teachingclass.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.application.teachingclass.support.ClassViews;
import io.trellis.classroom.application.teachingclass.validation.ClassDetails;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateClassUseCase {
  static final String AUDIT_ACTION = "class.created";

  private final TeachingClassRepository classRepository;
  private final ClassViews classViews;
  private final ValidationPipeline<ClassDetails> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = TeachingClass.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "class.create")
  public ClassView execute(
      final RequestContext ctx, final ClassDetails details, final String idempotencyKey) {
    validationPipeline.validate(ctx, details);

    final TeachingClass created =
        classRepository.create(
            Caller.userId(ctx), details.name(), details.description(), clock.instant());
    return classViews.viewOf(created);
  }
}
