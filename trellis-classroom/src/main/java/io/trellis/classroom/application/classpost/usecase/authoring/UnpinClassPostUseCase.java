package io.trellis.classroom.application.classpost.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.mapper.ClassPostMapper;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.application.classpost.support.ClassPosts;
import io.trellis.classroom.application.classpost.support.PostAudit;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.domain.classpost.model.ClassPost;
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
public class UnpinClassPostUseCase {
  static final String AUDIT_ACTION = "class_post.unpinned";

  private final ClassPosts posts;
  private final ClassPostRepository postRepository;
  private final PostAudit postAudit;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Observed(name = "class-post.unpin")
  public ClassPostView execute(
      final RequestContext ctx, final String id, final long expectedVersion) {
    final ClassPost post = posts.requireWritable(ctx, id, expectedVersion);
    if (!post.isPinned()) {
      return ClassPostMapper.toClassPostView(post);
    }

    final Instant now = clock.instant();
    final ClassPost unpinned = post.unpin(now);
    postRepository.update(unpinned);
    postAudit.record(ctx, AUDIT_ACTION, unpinned, now);
    return ClassPostMapper.toClassPostView(unpinned);
  }
}
