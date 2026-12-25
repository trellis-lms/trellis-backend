package io.trellis.learningcontent.domain.videolesson.value;

/** The order of the teacher's lesson list. */
public enum LessonSort {
  UPDATED,
  /** Active lessons by their next due date, then the rest, newest first. */
  DUE,
  TITLE
}
