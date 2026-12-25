package io.trellis.learningcontent.domain.videolesson.value;

/** Where a student stands with the exam that ends a lesson. */
public enum QuizState {
  /** Nothing is asked any more: the exam was cancelled. */
  NONE,
  HANDED_IN,
  MISSED,
  WAITING
}
