package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptStarts;
import io.trellis.assessment.application.attempt.view.CreatedAttemptView;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.SeenRound;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts an attempt through a link, giving a person new to the round a seat marked as the link's.
 * They join no class.
 *
 * <p>Locks are taken in one order: the round row (shared here, exclusive for a change of its link),
 * then the participant row, then the running attempt. So the link cannot be switched off or
 * replaced between being read and the attempt being stored.
 */
@Service
@RequiredArgsConstructor
public class StartLinkAttemptUseCase {
  private final LinkRepository linkRepository;
  private final RoundRepository roundRepository;
  private final StudentRounds studentRounds;
  private final AttemptStarts starts;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Idempotent(
      key =
          "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #code + '/'"
              + " + #idempotencyKey")
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "exam-link.start")
  public CreatedAttemptView execute(
      final RequestContext ctx,
      final String code,
      final String idempotencyKey,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    final Long studentId = Caller.ownerId(ctx);
    final ShortCode wanted = ShortCode.parse(code).orElseThrow(AssessmentErrors::examLinkNotFound);
    final ExamRound round =
        linkRepository
            .roundIdOf(wanted)
            .flatMap(roundRepository::shareById)
            .orElseThrow(AssessmentErrors::examLinkNotFound);
    // First read of the link, under the round's lock. A row loaded before the lock would be handed
    // back again from the persistence context, hiding a switch that committed during the wait.
    final ExamRoundLink link = linkRepository.findByCode(wanted).orElseThrow();
    if (round.isOwnedBy(studentId)) {
      throw AssessmentErrors.attemptNotAllowed(round.id().toString());
    }

    final Optional<SeenRound> seen = studentRounds.find(studentId, round.id());
    return starts.start(
        ctx,
        seen.orElseGet(() -> seat(studentId, round, link)),
        Taker.student(studentId),
        client,
        deviceToken);
  }

  /** Gives a person who does not reach the round a seat in it, through a working code. */
  private SeenRound seat(final Long studentId, final ExamRound round, final ExamRoundLink link) {
    if (!link.enabled()) {
      throw AssessmentErrors.examLinkNotFound();
    }
    final String roundId = round.id().toString();
    final Instant now = clock.now();
    if (round.stateAt(now) != RoundState.OPEN) {
      throw AssessmentErrors.roundState(roundId, round.stateAt(now));
    }

    final Taker taker = Taker.student(studentId);
    // Checked before the row changes: a refused attempt does not roll the transaction back.
    if (roundRepository.lockParticipant(round.id(), taker, now).barred()) {
      throw AssessmentErrors.attemptNotAllowed(roundId);
    }
    roundRepository.enterThroughLink(round.id(), taker);
    return studentRounds.find(studentId, round.id()).orElseThrow();
  }
}
