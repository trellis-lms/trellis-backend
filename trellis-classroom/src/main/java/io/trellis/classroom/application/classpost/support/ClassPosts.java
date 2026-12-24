package io.trellis.classroom.application.classpost.support;

import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds a post of the caller's own class. Another teacher's post and a missing one answer the same
 * 404.
 */
@Service
@RequiredArgsConstructor
public class ClassPosts {
  private final ClassPostRepository postRepository;
  private final TeachingClassRepository classRepository;

  public ClassPost requireOwned(final RequestContext ctx, final String id) {
    final Long ownerId = Caller.userId(ctx);
    return Caller.parseId(id)
        .flatMap(postRepository::findById)
        .filter(
            post ->
                classRepository
                    .findById(post.classId())
                    .filter(teachingClass -> teachingClass.isOwnedBy(ownerId))
                    .isPresent())
        .orElseThrow(() -> ClassroomErrors.postNotFound(id));
  }

  /**
   * The post, locked for a change at {@code expectedVersion}, with its class held against archive
   * until the transaction ends. Refused while the class is archived.
   */
  public ClassPost requireWritable(
      final RequestContext ctx, final String id, final long expectedVersion) {
    return requireWritable(ctx, id, expectedVersion, classRepository::lockForShare);
  }

  /** Same, holding the class exclusively so that its pinned posts can be counted. */
  public ClassPost requirePinnable(
      final RequestContext ctx, final String id, final long expectedVersion) {
    return requireWritable(ctx, id, expectedVersion, classRepository::lockForUpdate);
  }

  private ClassPost requireWritable(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final Function<Long, Optional<TeachingClass>> classLock) {
    final Long ownerId = Caller.userId(ctx);
    final Long postId = Caller.parseId(id).orElseThrow(() -> ClassroomErrors.postNotFound(id));
    final TeachingClass teachingClass =
        postRepository
            .classIdOf(postId)
            .flatMap(classLock)
            .filter(found -> found.isOwnedBy(ownerId))
            .orElseThrow(() -> ClassroomErrors.postNotFound(id));
    if (teachingClass.isArchived()) {
      throw ClassroomErrors.classArchived(teachingClass.id().toString());
    }

    final ClassPost post =
        postRepository.lockForUpdate(postId).orElseThrow(() -> ClassroomErrors.postNotFound(id));
    if (post.version() != expectedVersion) {
      throw ClassroomErrors.postVersionMismatch(id, post.version(), expectedVersion);
    }
    return post;
  }
}
