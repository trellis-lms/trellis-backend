package io.trellis.assessment.application.selfstudy.usecase.examining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.PracticeQuestionState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.MockExamMapper;
import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.application.selfstudy.port.MockQuestionReader;
import io.trellis.assessment.application.selfstudy.port.PracticeSetQueries;
import io.trellis.assessment.application.selfstudy.support.MockExamSubmitter;
import io.trellis.assessment.application.selfstudy.support.MockExams;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.validation.StartMockExamCommand;
import io.trellis.assessment.application.selfstudy.view.MockExamView;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.MockSettings;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.MockExamMarking;
import io.trellis.assessment.domain.selfstudy.policy.PracticeProgress;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StartMockExamUseCase {
  private final PracticeSets practiceSets;
  private final PracticeSetQueries setQueries;
  private final MockExamRepository exams;
  private final MockExams ownExams;
  private final MockExamSubmitter submitter;
  private final MockQuestionReader reader;
  private final ValidationPipeline<StartMockExamCommand> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "mock-exam.start")
  public MockExamView execute(
      final RequestContext ctx, final String setId, final StartMockExamCommand command) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    validationPipeline.validate(ctx, command);
    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    submitter.submitExpired(ctx, set, now);

    final Optional<MockExam> sent =
        exams.findByClientId(set.learnerId(), command.clientAttemptId());
    if (sent.isPresent()) {
      return MockExamMapper.toMockExamView(resent(set, sent.get(), command), now);
    }

    final MockSettings settings = command.settings();
    final Integer minutes = settings.timeLimitMinutes();
    final MockExam exam =
        new MockExam(
            null,
            set.id(),
            set.learnerId(),
            command.clientAttemptId(),
            settings,
            picked(set, settings).stream().map(reader::read).toList(),
            List.of(),
            now,
            minutes == null ? null : now.plus(Duration.ofMinutes(minutes)),
            null,
            null);
    return MockExamMapper.toMockExamView(exams.create(exam), now);
  }

  private static MockExam resent(
      final PracticeSet set, final MockExam stored, final StartMockExamCommand command) {
    if (!stored.setId().equals(set.id()) || !stored.settings().equals(command.settings())) {
      throw AssessmentErrors.mockExamConflict(command.clientAttemptId());
    }
    return stored;
  }

  private List<PracticeQuestion> picked(final PracticeSet set, final MockSettings settings) {
    final List<PracticeQuestion> pool = new ArrayList<>(pool(set, settings));
    if (pool.isEmpty()) {
      throw AssessmentErrors.mockExamEmpty();
    }
    final int count =
        settings.questionCount() == null
            ? pool.size()
            : Math.min(settings.questionCount(), pool.size());
    if (settings.shuffle()) {
      Collections.shuffle(pool, ThreadLocalRandom.current());
    }
    return pool.subList(0, count);
  }

  private List<PracticeQuestion> pool(final PracticeSet set, final MockSettings settings) {
    final List<PracticeQuestion> all = set.questions().items();
    if (settings.retryOf() != null) {
      final Set<String> wrong = wrongIn(ownExams.require(set, settings.retryOf()));
      return all.stream().filter(question -> wrong.contains(question.id())).toList();
    }
    if (settings.onlyWrong()) {
      final PracticeProgress progress =
          new PracticeProgress(all, setQueries.questionRecords(List.of(set.id())));
      return all.stream()
          .filter(question -> progress.stateOf(question.id()) == PracticeQuestionState.MISSED)
          .toList();
    }
    return all;
  }

  private static Set<String> wrongIn(final MockExam exam) {
    if (exam.isOpen()) {
      return Set.of();
    }
    final Map<String, MockAnswer> answers = MockExamMarking.byQuestion(exam.answers());
    return exam.questions().stream()
        .filter(
            question -> {
              final MockMark mark = MockExamMarking.mark(question, answers.get(question.id()));
              return mark == MockMark.WRONG || mark == MockMark.PARTIAL;
            })
        .map(MockQuestion::id)
        .collect(Collectors.toSet());
  }
}
