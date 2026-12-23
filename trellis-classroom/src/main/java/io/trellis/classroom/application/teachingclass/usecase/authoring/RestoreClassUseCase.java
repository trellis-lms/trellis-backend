package io.trellis.classroom.application.teachingclass.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.application.teachingclass.support.ClassViews;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Makes an archived class active again. Codes revoked by the archive stay revoked. */
@Service
@RequiredArgsConstructor
public class RestoreClassUseCase {
  static final String AUDIT_ACTION = "class.restored";

  private final TeachingClassRepository classRepository;
  private final TeachingClasses classes;
  private final ClassViews classViews;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = TeachingClass.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "class.restore")
  public ClassView execute(final RequestContext ctx, final String id, final long expectedVersion) {
    final TeachingClass teachingClass = classes.requireOwnedForUpdate(ctx, id);
    if (!teachingClass.isArchived()) {
      throw ClassroomErrors.classNotArchived(id);
    }
    if (teachingClass.version() != expectedVersion) {
      throw ClassroomErrors.versionMismatch(id, teachingClass.version(), expectedVersion);
    }

    final TeachingClass restored = teachingClass.restore(clock.instant());
    classRepository.update(restored);
    return classViews.viewOf(restored);
  }
}
