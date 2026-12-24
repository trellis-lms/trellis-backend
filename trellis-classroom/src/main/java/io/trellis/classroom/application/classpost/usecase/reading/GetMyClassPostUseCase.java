package io.trellis.classroom.application.classpost.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.mapper.ClassPostMapper;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.application.classpost.support.PostViews;
import io.trellis.classroom.application.classpost.view.MyClassPostView;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.RosterQueries;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
import io.trellis.classroom.domain.classpost.model.ClassPost;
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
public class GetMyClassPostUseCase {
  private final RosterQueries rosterQueries;
  private final ClassPostRepository postRepository;
  private final PostViews postViews;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_JOIN)
  @Transactional(readOnly = true)
  @Observed(name = "class-post.get-mine")
  public MyClassPostView execute(final RequestContext ctx, final String id) {
    final Long studentId = Caller.userId(ctx);
    final ClassPost post =
        Caller.parseId(id)
            .flatMap(postRepository::findById)
            .filter(ClassPost::isPublished)
            .orElseThrow(() -> ClassroomErrors.postNotFound(id));
    final MyClassRecord record =
        rosterQueries
            .classOf(post.classId(), studentId)
            .orElseThrow(() -> ClassroomErrors.postNotFound(id));

    return postViews
        .viewsOf(List.of(ClassPostMapper.toPublishedPostRecord(post)), record.name())
        .getFirst();
  }
}
