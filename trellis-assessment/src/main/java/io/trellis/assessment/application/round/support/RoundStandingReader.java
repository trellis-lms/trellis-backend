package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.RoundHead;
import io.trellis.assessment.api.RoundStanding;
import io.trellis.assessment.api.RoundStandings;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundStandingState;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.port.RoundStandingQueries;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Reads rounds for other modules, as they are now whatever the stored state says. */
@Service
@RequiredArgsConstructor
public class RoundStandingReader implements RoundStandings {
  private final RoundRepository roundRepository;
  private final RoundStandingQueries queries;
  private final RoundClock clock;

  @Override
  public Map<Long, RoundHead> heads(final Collection<Long> roundIds) {
    final Instant now = clock.now();
    return roundsOf(roundIds).values().stream()
        .collect(Collectors.toMap(ExamRound::id, round -> headOf(round, now)));
  }

  @Override
  public Map<Long, Map<Long, RoundStanding>> of(
      final Collection<Long> roundIds, final Collection<Long> studentIds) {
    if (roundIds.isEmpty() || studentIds.isEmpty()) {
      return Map.of();
    }
    final Instant now = clock.now();
    final Map<Long, ExamRound> rounds = roundsOf(roundIds);
    final List<Taker> takers = studentIds.stream().map(Taker::student).toList();
    final Map<String, Instant> handedIn =
        queries.firstHandIns(roundIds, takers, now.minus(ExamAttempt.GRACE)).stream()
            .collect(
                Collectors.toMap(
                    row -> key(row.roundId(), row.taker().studentId()),
                    RoundStandingQueries.FirstHandIn::handedInAt));
    final Map<String, Boolean> barred =
        queries.barred(roundIds, takers).stream()
            .collect(
                Collectors.toMap(
                    row -> key(row.roundId(), row.taker().studentId()),
                    RoundStandingQueries.Barred::voided));
    return roundIds.stream()
        .distinct()
        .collect(
            Collectors.toMap(
                Function.identity(),
                roundId ->
                    studentIds.stream()
                        .distinct()
                        .collect(
                            Collectors.toMap(
                                Function.identity(),
                                studentId ->
                                    standingOf(
                                        rounds.get(roundId),
                                        handedIn.get(key(roundId, studentId)),
                                        barred.get(key(roundId, studentId)),
                                        now)))));
  }

  private Map<Long, ExamRound> roundsOf(final Collection<Long> roundIds) {
    return roundRepository.findAllById(List.copyOf(roundIds)).stream()
        .collect(Collectors.toMap(ExamRound::id, Function.identity()));
  }

  private static RoundStanding standingOf(
      final ExamRound round, final Instant handedInAt, final Boolean voided, final Instant now) {
    if (round == null || round.stateAt(now) == RoundState.CANCELLED) {
      return new RoundStanding(RoundStandingState.NONE, null);
    }
    if (Boolean.TRUE.equals(voided)) {
      return new RoundStanding(RoundStandingState.MISSED, null);
    }
    if (handedInAt != null) {
      return new RoundStanding(RoundStandingState.HANDED_IN, handedInAt);
    }
    final RoundState state = round.stateAt(now);
    final boolean over = state == RoundState.CLOSED || state == RoundState.ARCHIVED;
    return new RoundStanding(
        voided != null || over ? RoundStandingState.MISSED : RoundStandingState.WAITING, null);
  }

  private static RoundHead headOf(final ExamRound round, final Instant now) {
    final boolean forClasses = round.settings().audience() == RoundAudience.CLASSES;
    final RoundState state = round.stateAt(now);
    return new RoundHead(
        round.id(),
        round.ownerId(),
        round.settings().name(),
        forClasses ? round.settings().classIds() : List.of(),
        forClasses,
        state == RoundState.DRAFT || state == RoundState.SCHEDULED || state == RoundState.OPEN);
  }

  private static String key(final Long roundId, final Long studentId) {
    return roundId + "/" + studentId;
  }
}
