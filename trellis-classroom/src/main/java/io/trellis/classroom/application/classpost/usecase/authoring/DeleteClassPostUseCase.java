package io.trellis.classroom.application.classpost.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.application.classpost.support.ClassPosts;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteClassPostUseCase {
  static final String AUDIT_ACTION = "class_post.deleted";

  private final ClassPosts posts;
  private final ClassPostRepository postRepository;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ClassPost.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "class-post.delete")
  public void execute(final RequestContext ctx, final String id, final long expectedVersion) {
    postRepository.delete(posts.requireWritable(ctx, id, expectedVersion));
  }
}
