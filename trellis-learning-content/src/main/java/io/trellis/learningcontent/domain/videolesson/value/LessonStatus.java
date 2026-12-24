package io.trellis.learningcontent.domain.videolesson.value;

/**
 * Where a lesson stands: never saved, saved and not yet given to a class, given with a due date
 * still ahead, or given with every due date passed.
 */
public enum LessonStatus {
  DRAFT,
  UNASSIGNED,
  ACTIVE,
  ENDED
}
