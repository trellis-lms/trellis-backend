package io.trellis.classroom.application.classpost.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.classpost.mapper.ClassPostMapper;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.application.classpost.support.PostAudit;
import io.trellis.classroom.application.classpost.support.PostNotices;
import io.trellis.classroom.application.classpost.validation.NewPosts;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Writes one post on each class, all of them or none. */
@Service
@RequiredArgsConstructor
public class CreateClassPostsUseCase {
  static final String AUDIT_ACTION = "class_post.created";

  private final ClassPostRepository postRepository;
  private final ClassRoster classRoster;
  private final PostNotices postNotices;
  private final ValidationPipeline<NewPosts> validationPipeline;
  private final PostAudit postAudit;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "class-post.create")
  public List<ClassPostView> execute(
      final RequestContext ctx, final NewPosts posts, final String idempotencyKey) {
    validationPipeline.validate(ctx, posts);

    final Long authorId = Caller.userId(ctx);
    final Map<String, Long> classIds = parsed(posts.classIds());
    final Map<Long, ClassHead> heads = classRoster.lockClasses(classIds.values());
    requireOwnedAndActive(authorId, posts.classIds(), classIds, heads);

    final Instant now = clock.instant();
    final ClassPostState state = posts.publish() ? ClassPostState.PUBLISHED : ClassPostState.DRAFT;
    final Map<Long, List<Long>> members =
        posts.publish() ? membersOf(classIds.values().stream().toList()) : Map.of();

    return posts.classIds().stream()
        .map(classIds::get)
        .map(
            classId -> {
              final ClassPost post =
                  postRepository.create(
                      classId,
                      authorId,
                      posts.details().title(),
                      posts.details().body(),
                      state,
                      now);
              postAudit.record(ctx, AUDIT_ACTION, post, now);
              postNotices.published(
                  ctx, post, heads.get(classId).name(), members.getOrDefault(classId, List.of()));
              return ClassPostMapper.toClassPostView(post);
            })
        .toList();
  }

  private static Map<String, Long> parsed(final List<String> wireIds) {
    return wireIds.stream()
        .collect(
            Collectors.toMap(
                wireId -> wireId,
                wireId ->
                    Caller.parseId(wireId)
                        .orElseThrow(() -> ClassroomErrors.classNotFound(wireId))));
  }

  private static void requireOwnedAndActive(
      final Long authorId,
      final List<String> wireIds,
      final Map<String, Long> classIds,
      final Map<Long, ClassHead> heads) {
    for (final String wireId : wireIds) {
      final ClassHead head = heads.get(classIds.get(wireId));
      if (head == null || !head.ownerId().equals(authorId)) {
        throw ClassroomErrors.classNotFound(wireId);
      }
    }
    for (final String wireId : wireIds) {
      if (heads.get(classIds.get(wireId)).archived()) {
        throw ClassroomErrors.classArchived(wireId);
      }
    }
  }

  private Map<Long, List<Long>> membersOf(final List<Long> classIds) {
    return classRoster.activeMembersOf(classIds).stream()
        .collect(
            Collectors.groupingBy(
                ClassMembership::classId,
                Collectors.mapping(ClassMembership::studentId, Collectors.toList())));
  }
}
