package io.trellis.assessment.api;

import java.util.Optional;

/** One exam round as a student it was given to reads it. */
public interface ExamAssignments {
  /** Empty for a round the student may not see, whatever the reason. */
  Optional<ExamAssignmentDetail> detailOf(Long studentId, String roundId);
}
