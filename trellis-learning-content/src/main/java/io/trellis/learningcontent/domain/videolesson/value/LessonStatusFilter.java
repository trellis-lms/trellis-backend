package io.trellis.learningcontent.domain.videolesson.value;

/** What the list can be narrowed to: a status, or lessons with a student past a due date. */
public enum LessonStatusFilter {
  DRAFT,
  UNASSIGNED,
  ACTIVE,
  ENDED,
  OVERDUE
}
