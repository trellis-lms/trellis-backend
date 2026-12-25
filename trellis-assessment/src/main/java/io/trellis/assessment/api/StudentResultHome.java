package io.trellis.assessment.api;

/** The result figures of a student's home, in a fixed number of queries. */
public interface StudentResultHome {
  StudentResultSummary summaryOf(Long studentId, int limit);
}
