package io.trellis.assessment.application.questionset.port;

/** The course-enrollment way into an exam. Courses do not hold exams yet. */
public interface EnrollmentAccess {
  boolean grants(Long userId, Long questionSetId);
}
