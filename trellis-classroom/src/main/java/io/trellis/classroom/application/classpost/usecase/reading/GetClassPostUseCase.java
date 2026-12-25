package io.trellis.classroom.application.classpost.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.mapper.ClassPostMapper;
import io.trellis.classroom.application.classpost.support.ClassPosts;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetClassPostUseCase {
  private final ClassPosts posts;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_READ)
  @Transactional(readOnly = true)
  @Observed(name = "class-post.get")
  public ClassPostView execute(final RequestContext ctx, final String id) {
    return ClassPostMapper.toClassPostView(posts.requireOwned(ctx, id));
  }
}
