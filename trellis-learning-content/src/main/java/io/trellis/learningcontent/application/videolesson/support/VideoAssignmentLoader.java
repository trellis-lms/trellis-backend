package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Finds the caller's own assignment. Another teacher's and a missing one answer the same 404. */
@Service
@RequiredArgsConstructor
public class VideoAssignmentLoader {
  private final VideoAssignmentRepository assignmentRepository;

  public VideoAssignment requireOwned(final RequestContext ctx, final String id) {
    final Long ownerId = LessonOwners.ownerId(ctx);
    final long assignmentId;
    try {
      assignmentId = EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.assignmentNotFound(id);
    }
    return assignmentRepository
        .findById(assignmentId)
        .filter(assignment -> assignment.isOwnedBy(ownerId))
        .orElseThrow(() -> VideoLessonErrors.assignmentNotFound(id));
  }
}
