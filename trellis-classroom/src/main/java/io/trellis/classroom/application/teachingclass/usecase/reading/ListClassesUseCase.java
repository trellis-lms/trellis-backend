package io.trellis.classroom.application.teachingclass.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.ClassFilter;
import io.trellis.classroom.application.teachingclass.port.TeachingClassQueries;
import io.trellis.classroom.application.teachingclass.view.ClassListView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListClassesUseCase {
  private final TeachingClassQueries classQueries;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_READ)
  @Transactional(readOnly = true)
  @Observed(name = "class.list")
  public ClassListView execute(final RequestContext ctx, final ListClassesQuery query) {
    final Long ownerId = Caller.userId(ctx);
    final Instant now = clock.instant();
    return new ClassListView(
        classQueries.pageOwnedBy(
            ownerId,
            new ClassFilter(query.archived(), query.query()),
            query.after(),
            query.first(),
            now),
        classQueries.totalsOf(ownerId, now));
  }
}
