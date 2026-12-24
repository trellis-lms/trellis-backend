package io.trellis.classroom.application.classpost.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.port.ClassPostQueries;
import io.trellis.classroom.application.classpost.support.PostViews;
import io.trellis.classroom.application.classpost.view.MyClassPostView;
import io.trellis.classroom.application.classpost.view.PublishedPostRecord;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.RosterQueries;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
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
public class ListMyClassPostsUseCase {
  private final RosterQueries rosterQueries;
  private final ClassPostQueries postQueries;
  private final PostViews postViews;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_JOIN)
  @Transactional(readOnly = true)
  @Observed(name = "class-post.list-mine")
  public CursorPage<MyClassPostView> execute(
      final RequestContext ctx, final String classId, final ClassPostsQuery query) {
    final Long studentId = Caller.userId(ctx);
    final MyClassRecord record =
        Caller.parseId(classId)
            .flatMap(id -> rosterQueries.classOf(id, studentId))
            .orElseThrow(() -> ClassroomErrors.classNotFound(classId));

    final CursorPage<PublishedPostRecord> page =
        postQueries.publishedPageOf(record.classId(), query.after(), query.first());
    return new CursorPage<>(
        postViews.viewsOf(page.items(), record.name()), page.nextCursor(), page.hasNext());
  }
}
