package io.trellis.learningcontent.api;

/** What a student's home counts about their video lessons. */
public interface LearnerLessonCounts {
  /** Lessons given to the student that they have finished, exam included. */
  long completedBy(Long studentId);
}
