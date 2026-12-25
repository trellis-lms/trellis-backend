package io.trellis.classroom.application.classpost.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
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
public class PinClassPostUseCase {
  static final String AUDIT_ACTION = "class_post.pinned";

  private final ClassPosts posts;
  private final ClassPostRepository postRepository;
  private final PostAudit postAudit;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Observed(name = "class-post.pin")
  public ClassPostView execute(
      final RequestContext ctx, final String id, final long expectedVersion) {
    final ClassPost post = posts.requirePinnable(ctx, id, expectedVersion);
    if (!post.isPublished()) {
      throw ClassroomErrors.postNotPublished(id);
    }
    if (post.isPinned()) {
      return ClassPostMapper.toClassPostView(post);
    }
    if (postRepository.countPinned(post.classId()) >= ClassPost.MAX_PINNED_PER_CLASS) {
      throw ClassroomErrors.postPinLimit(post.classId().toString(), ClassPost.MAX_PINNED_PER_CLASS);
    }

    final Instant now = clock.instant();
    final ClassPost pinned = post.pin(now);
    postRepository.update(pinned);
    postAudit.record(ctx, AUDIT_ACTION, pinned, now);
    return ClassPostMapper.toClassPostView(pinned);
  }
}
