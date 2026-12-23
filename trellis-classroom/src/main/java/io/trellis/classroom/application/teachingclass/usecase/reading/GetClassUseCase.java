package io.trellis.classroom.application.teachingclass.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.teachingclass.support.ClassViews;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetClassUseCase {
  private final TeachingClasses classes;
  private final ClassViews classViews;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_READ)
  @Transactional(readOnly = true)
  @Observed(name = "class.get")
  public ClassView execute(final RequestContext ctx, final String id) {
    return classViews.viewOf(classes.requireOwned(ctx, id));
  }
}
