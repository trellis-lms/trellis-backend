package io.trellis.assessment.api;

/** The exam figures of a teacher's home, in a fixed number of queries. */
public interface TeacherExamHome {
  /** Over the teacher's own rounds only. */
  TeacherExamSummary summaryOf(Long ownerId, int limit);
}
