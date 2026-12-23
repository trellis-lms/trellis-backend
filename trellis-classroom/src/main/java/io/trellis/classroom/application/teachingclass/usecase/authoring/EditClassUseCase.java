package io.trellis.classroom.application.teachingclass.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.application.teachingclass.support.ClassViews;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.validation.ClassDetails;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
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

@Service
@RequiredArgsConstructor
public class EditClassUseCase {
  static final String AUDIT_ACTION = "class.edited";

  private final TeachingClassRepository classRepository;
  private final TeachingClasses classes;
  private final ClassViews classViews;
  private final ValidationPipeline<ClassDetails> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = TeachingClass.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "class.edit")
  public ClassView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final ClassDetails details) {
    final TeachingClass teachingClass = classes.requireOwnedForShare(ctx, id);
    if (teachingClass.isArchived()) {
      throw ClassroomErrors.classArchived(id);
    }
    if (teachingClass.version() != expectedVersion) {
      throw ClassroomErrors.versionMismatch(id, teachingClass.version(), expectedVersion);
    }
    validationPipeline.validate(ctx, details);

    final TeachingClass edited =
        teachingClass.edit(details.name(), details.description(), clock.instant());
    classRepository.update(edited);
    return classViews.viewOf(edited);
  }
}
