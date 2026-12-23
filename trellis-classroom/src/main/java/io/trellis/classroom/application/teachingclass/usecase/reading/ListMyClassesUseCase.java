package io.trellis.classroom.application.teachingclass.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.support.MyClasses;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListMyClassesUseCase {
  private final MyClasses myClasses;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_JOIN)
  @Transactional(readOnly = true)
  @Observed(name = "class.list-mine")
  public List<MyClassListItemView> execute(final RequestContext ctx) {
    return myClasses.listOf(Caller.userId(ctx));
  }
}
