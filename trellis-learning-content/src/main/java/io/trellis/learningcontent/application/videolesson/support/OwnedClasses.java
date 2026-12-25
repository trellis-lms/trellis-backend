package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the caller's own class, archived or not. Another teacher's and a missing one answer the
 * same 404.
 */
@Service
@RequiredArgsConstructor
public class OwnedClasses {
  private final ClassRoster classRoster;

  public long requireOwned(final RequestContext ctx, final String classId) {
    final Long ownerId = LessonOwners.ownerId(ctx);
    final long id;
    try {
      id = EntityIds.parse(classId);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.classNotFound(classId);
    }

    final ClassHead head = classRoster.classes(List.of(id)).get(id);
    if (head == null || !head.ownerId().equals(ownerId)) {
      throw VideoLessonErrors.classNotFound(classId);
    }
    return id;
  }
}
