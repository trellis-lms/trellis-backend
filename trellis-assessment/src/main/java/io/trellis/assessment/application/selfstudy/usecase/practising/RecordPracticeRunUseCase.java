package io.trellis.assessment.application.selfstudy.usecase.practising;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.port.PracticeRunRepository;
import io.trellis.assessment.application.selfstudy.support.PracticeRunGrading;
import io.trellis.assessment.application.selfstudy.support.PracticeRunRecorder;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.validation.PracticeRunCommand;
import io.trellis.assessment.application.selfstudy.view.PracticeRunView;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeRunAnswer;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.PracticeRunMarking;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecordPracticeRunUseCase {
  private final PracticeRunRecorder recorder;
  private final PracticeRunRepository runs;
  private final PracticeSets practiceSets;
  private final PracticeRunGrading grading;
  private final ValidationPipeline<PracticeRunCommand> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "practice-run.record")
  public PracticeRunView execute(
      final RequestContext ctx, final String setId, final PracticeRunCommand command) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    validationPipeline.validate(ctx, command);

    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    final List<PracticeRunAnswer> answers = grading.grade(set, command.mode(), command.answers());
    final PracticeRun run =
        new PracticeRun(
            null,
            set.id(),
            set.learnerId(),
            command.clientRunId(),
            PracticeRunMarking.score(command.mode(), answers),
            answers,
            practisedAt(command, now),
            now);
    final Optional<PracticeRun> saved = recorder.record(ctx, set, run);
    return PracticeSetMapper.toRunView(saved.orElseGet(() -> stored(run)));
  }

  /** A device clock running ahead must not date a run to a day that has not come. */
  private static Instant practisedAt(final PracticeRunCommand command, final Instant now) {
    final Instant claimed = command.practisedAt();
    return claimed == null || claimed.isAfter(now) ? now : claimed.truncatedTo(ChronoUnit.MICROS);
  }

  private PracticeRun stored(final PracticeRun resent) {
    return runs.findByClientId(resent.learnerId(), resent.clientRunId())
        .filter(resent::isSameRunAs)
        .orElseThrow(() -> AssessmentErrors.practiceRunConflict(resent.clientRunId()));
  }
}
