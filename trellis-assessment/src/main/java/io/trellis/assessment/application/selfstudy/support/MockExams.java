package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The exams of a set the caller owns; an exam of any other set does not exist. */
@Component
@RequiredArgsConstructor
public class MockExams {
  private final MockExamRepository exams;

  public MockExam require(final PracticeSet set, final String id) {
    return Caller.parseId(id)
        .flatMap(examId -> exams.find(examId, set.id(), set.learnerId()))
        .orElseThrow(() -> AssessmentErrors.mockExamNotFound(id));
  }
}
