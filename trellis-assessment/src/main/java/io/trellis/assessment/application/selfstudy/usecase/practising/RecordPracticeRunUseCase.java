package io.trellis.assessment.application.selfstudy.usecase.practising;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.event.PracticeRunRecordedV1;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.port.PracticeRunRepository;
import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.validation.PracticeRunCommand;
import io.trellis.assessment.application.selfstudy.view.PracticeRunView;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecordPracticeRunUseCase {
  private final MistakeRecorder mistakes;
  private final PracticeSetRepository sets;
  private final PracticeRunRepository runs;
  private final PracticeSets practiceSets;
  private final ValidationPipeline<PracticeRunCommand> validationPipeline;
  private final OutboxWriter outbox;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "practice-run.record")
  public PracticeRunView execute(
      final RequestContext ctx, final String setId, final PracticeRunCommand command) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    validationPipeline.validate(ctx, command);

    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    final PracticeRun run =
        new PracticeRun(
            null,
            set.id(),
            set.learnerId(),
            command.clientRunId(),
            command.score(),
            command.outcomes(),
            practisedAt(command, now),
            now);
    final Optional<PracticeRun> saved = runs.append(run);
    if (saved.isEmpty()) {
      return PracticeSetMapper.toRunView(stored(run));
    }

    sets.notePractice(set.id(), run.practisedAt(), run.score());
    mistakes.practised(set, saved.get());
    announce(ctx, saved.get());
    return PracticeSetMapper.toRunView(saved.get());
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

  private void announce(final RequestContext ctx, final PracticeRun run) {
    final PracticeRunRecordedV1 event =
        new PracticeRunRecordedV1(
            run.setId().toString(), run.learnerId().toString(), run.practisedAt());
    outbox.append(
        ctx,
        OutboxMessage.of(
                PracticeRunRecordedV1.EVENT_TYPE,
                PracticeRun.AGGREGATE_TYPE,
                run.id().toString(),
                event)
            .withVersion(PracticeRunRecordedV1.EVENT_VERSION));
  }
}
