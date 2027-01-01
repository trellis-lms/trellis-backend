package io.trellis.assessment.application.selfstudy.usecase.examining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.MockExamMapper;
import io.trellis.assessment.application.selfstudy.support.MockExamSubmitter;
import io.trellis.assessment.application.selfstudy.support.MockExams;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.validation.MockAnswersCommand;
import io.trellis.assessment.application.selfstudy.view.MockExamView;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SubmitMockExamUseCase {
  private final PracticeSets practiceSets;
  private final MockExams ownExams;
  private final MockExamSubmitter submitter;
  private final ValidationPipeline<MockAnswersCommand> validationPipeline;
  private final Clock clock;

  /**
   * A second hand-in answers the first one's result. Answers sent after the deadline are dropped,
   * so the exam is marked on what was saved in time.
   *
   * @param answers null to hand in what is saved
   */
  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "mock-exam.submit")
  public MockExamView execute(
      final RequestContext ctx,
      final String setId,
      final String examId,
      final List<MockAnswer> answers) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    final MockExam exam = ownExams.require(set, examId);
    final Instant now = clock.instant();
    if (!exam.isOpen()) {
      return MockExamMapper.toMockExamView(exam, now);
    }
    MockExam last = exam;
    if (answers != null && !exam.isPastDeadline(now)) {
      validationPipeline.validate(ctx, new MockAnswersCommand(exam.questions(), answers));
      last = exam.answered(answers);
    }
    return MockExamMapper.toMockExamView(submitter.submit(ctx, set, last, now), now);
  }
}
