package io.trellis.assessment.application.selfstudy.usecase.examining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.MockExamMapper;
import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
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
public class SaveMockAnswersUseCase {
  private final PracticeSets practiceSets;
  private final MockExams ownExams;
  private final MockExamRepository exams;
  private final ValidationPipeline<MockAnswersCommand> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "mock-exam.save")
  public MockExamView execute(
      final RequestContext ctx,
      final String setId,
      final String examId,
      final List<MockAnswer> answers) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    final MockExam exam = ownExams.require(set, examId);
    final Instant now = clock.instant();
    if (!exam.isOpen() || exam.isPastDeadline(now)) {
      throw AssessmentErrors.mockExamClosed(examId);
    }
    validationPipeline.validate(ctx, new MockAnswersCommand(exam.questions(), answers));

    final MockExam next = exam.answered(answers);
    exams.save(next);
    return MockExamMapper.toMockExamView(next, now);
  }
}
