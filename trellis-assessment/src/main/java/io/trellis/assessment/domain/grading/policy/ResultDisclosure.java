package io.trellis.assessment.domain.grading.policy;

import io.trellis.assessment.api.dto.QuestionMark;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundRelease;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.NewAttemptPolicy;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.ResultChannel;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundReleaseRules;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** What of a released paper its student may read. Every student read goes through here. */
public final class ResultDisclosure {
  private ResultDisclosure() {}

  /**
   * What the round knows of the seat a paper was written from.
   *
   * @param barred restricted or invalidated in the round
   * @param mayWriteAgain a paper of the seat is running, or it may still begin another
   */
  public record Seat(boolean barred, boolean mayWriteAgain) {
    /**
     * @param attempts every attempt of the seat in the round
     */
    public static Seat of(
        final RoundSettings settings,
        final Taker taker,
        final List<ExamAttempt> attempts,
        final boolean barred,
        final Instant now) {
      // Whoever holds the link can take another guest seat, a classmate of the same round included.
      final boolean anotherSeat = taker.isGuest() && !settings.linkOnly();
      return new Seat(
          barred,
          anotherSeat
              || attempts.stream().anyMatch(attempt -> attempt.active(now))
              || NewAttemptPolicy.refusal(settings, attempts.size(), false, now).isEmpty());
    }
  }

  /** Whether a release could ever open anything, now or later. */
  public static boolean opensSomething(final RoundReleaseRules rules) {
    return Stream.of(
            rules.score(), rules.responses(), rules.answers(), rules.explanations(), rules.marks())
        .anyMatch(rule -> rule != RoundRelease.NEVER);
  }

  /**
   * Whether a result, or part of it, can open as a paper is handed in, without the teacher
   * releasing it: the round asks for that and its rules open something.
   */
  public static boolean opensAtHandIn(final RoundSettings settings) {
    return settings.releaseAtHandIn() && opensSomething(settings.release());
  }

  /**
   * From when each part of a released paper is open, as the round stands now; a part that is absent
   * never opens unless the round or the seat changes. A time in the past, {@link Instant#EPOCH}
   * among them, means it is open. In an exam, answers and explanations stay shut while anyone may
   * still be writing, and marks while this seat may, whatever the rules say. This is the only place
   * the rule lives.
   *
   * @param score the score of the released grade
   */
  public static Map<ResultChannel, Instant> openingTimes(
      final ExamRelease release, final BigDecimal score, final ExamRound round, final Seat seat) {
    return openingTimes(release.rules(), score.compareTo(release.threshold()) >= 0, round, seat);
  }

  /** The parts of a released paper open at this moment. */
  public static Set<ResultChannel> openParts(
      final ExamRelease release,
      final BigDecimal score,
      final ExamRound round,
      final Seat seat,
      final Instant now) {
    return openAt(openingTimes(release, score, round, seat), now);
  }

  /**
   * The parts open of a paper that waits for its teacher, so has no release yet: where the round
   * opens results at hand-in and shows marks, the student reads their own answers and the marks
   * given so far. Everything that depends on the final grade stays shut.
   */
  public static Set<ResultChannel> openWhileMarking(
      final ExamRound round, final Seat seat, final Instant now) {
    final RoundSettings settings = round.settings();
    final RoundReleaseRules rules = settings.release();
    if (!settings.releaseAtHandIn() || rules.marks() == RoundRelease.NEVER) {
      return EnumSet.noneOf(ResultChannel.class);
    }
    final RoundReleaseRules meanwhile =
        new RoundReleaseRules(
            RoundRelease.NEVER,
            rules.responses(),
            RoundRelease.NEVER,
            RoundRelease.NEVER,
            rules.marks());
    return openAt(openingTimes(meanwhile, false, round, seat), now);
  }

  private static Map<ResultChannel, Instant> openingTimes(
      final RoundReleaseRules rules,
      final boolean thresholdMet,
      final ExamRound round,
      final Seat seat) {
    final Map<ResultChannel, Instant> opening = new EnumMap<>(ResultChannel.class);
    if (seat.barred() || round.state() == RoundState.CANCELLED) {
      return opening;
    }
    final Optional<Instant> closing = closingTimeOf(round);
    for (final ResultChannel channel : ResultChannel.values()) {
      final Optional<Instant> ruled =
          switch (ruleOf(rules, channel)) {
            case NEVER -> Optional.empty();
            case FINAL -> Optional.of(Instant.EPOCH);
            case CLOSED -> closing;
            case THRESHOLD -> Optional.of(Instant.EPOCH).filter(always -> thresholdMet);
          };
      final Optional<Instant> from =
          heldUntilClosing(channel, round.settings().mode(), seat)
              ? ruled.flatMap(at -> closing.map(end -> at.isAfter(end) ? at : end))
              : ruled;
      from.ifPresent(at -> opening.put(channel, at));
    }
    return opening;
  }

  private static boolean heldUntilClosing(
      final ResultChannel channel, final RoundMode mode, final Seat seat) {
    return mode == RoundMode.EXAM
        && switch (channel) {
          case ANSWERS, EXPLANATIONS -> true;
          case MARKS -> seat.mayWriteAgain();
          case SCORE, RESPONSES -> false;
        };
  }

  private static Set<ResultChannel> openAt(
      final Map<ResultChannel, Instant> opening, final Instant now) {
    final Set<ResultChannel> open = EnumSet.noneOf(ResultChannel.class);
    opening.forEach(
        (channel, from) -> {
          if (!from.isAfter(now)) {
            open.add(channel);
          }
        });
    return open;
  }

  /** When the round stops or stopped taking work; empty while nothing says it will. */
  private static Optional<Instant> closingTimeOf(final ExamRound round) {
    return switch (round.state()) {
      case CLOSED, ARCHIVED ->
          Optional.of(round.closedAt() == null ? Instant.EPOCH : round.closedAt());
      case SCHEDULED, OPEN -> Optional.ofNullable(round.settings().closesAt());
      case DRAFT, CANCELLED -> Optional.empty();
    };
  }

  /**
   * Whether the key and the explanation of a question may be shown, where their parts are open:
   * when incorrect answers are hidden, only for a question with full points.
   */
  public static boolean keyMayShow(final GradeItem item, final boolean hideIncorrectAnswers) {
    return !hideIncorrectAnswers
        || item != null && !item.pending() && item.points().compareTo(item.maxPoints()) >= 0;
  }

  /**
   * Whether the points of one question may be shown. Beside the student's own answer they give the
   * key away, so they show only where the key does: an exam still being written hides them because
   * its answers are shut. The paper's total follows the score rule alone.
   */
  public static boolean pointsMayShow(
      final GradeItem item, final Set<ResultChannel> open, final boolean hideIncorrectAnswers) {
    return open.contains(ResultChannel.SCORE)
        && open.contains(ResultChannel.ANSWERS)
        && keyMayShow(item, hideIncorrectAnswers);
  }

  /**
   * Right, partly or wrong, where the marks are open or the points show it anyway; null otherwise.
   * A question nobody has marked yet is waiting, never wrong.
   */
  public static QuestionMark markOf(
      final GradeItem item, final Set<ResultChannel> open, final boolean hideIncorrectAnswers) {
    if (item == null
        || !(open.contains(ResultChannel.MARKS)
            || pointsMayShow(item, open, hideIncorrectAnswers))) {
      return null;
    }
    if (item.pending()) {
      return QuestionMark.WAITING;
    }
    if (item.points().compareTo(item.maxPoints()) >= 0) {
      return QuestionMark.RIGHT;
    }
    return item.points().signum() > 0 ? QuestionMark.PARTLY : QuestionMark.WRONG;
  }

  private static RoundRelease ruleOf(final RoundReleaseRules rules, final ResultChannel channel) {
    return switch (channel) {
      case SCORE -> rules.score();
      case RESPONSES -> rules.responses();
      case ANSWERS -> rules.answers();
      case EXPLANATIONS -> rules.explanations();
      case MARKS -> rules.marks();
    };
  }
}
