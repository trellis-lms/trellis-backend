package io.trellis.classroom.application.classpost.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.mapper.ClassPostMapper;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.application.classpost.support.ClassPosts;
import io.trellis.classroom.application.classpost.support.PostNotices;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PublishClassPostUseCase {
  static final String AUDIT_ACTION = "class_post.published";

  private final ClassPosts posts;
  private final ClassPostRepository postRepository;
  private final ClassRoster classRoster;
  private final PostNotices postNotices;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ClassPost.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "class-post.publish")
  public ClassPostView execute(
      final RequestContext ctx, final String id, final long expectedVersion) {
    final ClassPost post = posts.requireWritable(ctx, id, expectedVersion);
    if (post.isPublished()) {
      throw ClassroomErrors.postAlreadyPublished(id);
    }

    final ClassPost published = post.publish(clock.instant());
    postRepository.update(published);
    final ClassHead head = classRoster.classes(List.of(post.classId())).get(post.classId());
    final List<Long> students =
        classRoster.activeMembersOf(List.of(post.classId())).stream()
            .map(ClassMembership::studentId)
            .toList();
    postNotices.published(ctx, published, head.name(), students);
    return ClassPostMapper.toClassPostView(published);
  }
}
