package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.api.event.PracticeRunRecordedV1;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.selfstudy.port.PracticeRunRepository;
import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Keeps one practice of a set: its progress, mistakes and streak. The caller holds the set's lock.
 */
@Component
@RequiredArgsConstructor
public class PracticeRunRecorder {
  private final MistakeRecorder mistakes;
  private final PracticeSetRepository sets;
  private final PracticeRunRepository runs;
  private final OutboxWriter outbox;

  /** Empty when the learner already has a run with this client id. */
  public Optional<PracticeRun> record(
      final RequestContext ctx, final PracticeSet set, final PracticeRun run) {
    final Optional<PracticeRun> saved = runs.append(run);
    if (saved.isPresent()) {
      sets.notePractice(set.id(), run.practisedAt(), run.score());
      mistakes.practised(set, saved.get());
      announce(ctx, saved.get());
    }
    return saved;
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
