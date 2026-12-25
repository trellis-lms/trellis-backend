package io.trellis.classroom.application.teachingclass.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.support.MyClasses;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListMyClassmatesUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final MyClasses myClasses;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_JOIN)
  @Transactional(readOnly = true)
  @Observed(name = "class.classmates")
  public CursorPage<String> execute(
      final RequestContext ctx,
      final String id,
      final String q,
      final int first,
      final String after) {
    return myClasses.classmatesOf(
        Caller.userId(ctx), id, q, Math.clamp(first, 1, MAX_FIRST), after);
  }
}
