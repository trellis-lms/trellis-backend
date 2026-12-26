package io.trellis.assessment.domain.grading.policy;

import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundRelease;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.ResultChannel;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundReleaseRules;
import io.trellis.assessment.domain.round.model.RoundSettings;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** What of a released paper its student may read. Every student read goes through here. */
public final class ResultDisclosure {
  private ResultDisclosure() {}

  /** Whether a release could ever open anything, now or later. */
  public static boolean opensSomething(final RoundReleaseRules rules) {
    return Stream.of(rules.score(), rules.responses(), rules.answers(), rules.explanations())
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
   * still be writing, whatever the rules say. This is the only place the rule lives.
   *
   * @param score the score of the released grade
   * @param barred the student is restricted or invalidated in the round
   */
  public static Map<ResultChannel, Instant> openingTimes(
      final ExamRelease release,
      final BigDecimal score,
      final ExamRound round,
      final boolean barred) {
    final Map<ResultChannel, Instant> opening = new EnumMap<>(ResultChannel.class);
    if (barred || round.state() == RoundState.CANCELLED) {
      return opening;
    }
    final Optional<Instant> closing = closingTimeOf(round);
    for (final ResultChannel channel : ResultChannel.values()) {
      final Optional<Instant> ruled =
          switch (ruleOf(release.rules(), channel)) {
            case NEVER -> Optional.empty();
            case FINAL -> Optional.of(Instant.EPOCH);
            case CLOSED -> closing;
            case THRESHOLD ->
                Optional.of(Instant.EPOCH)
                    .filter(always -> score.compareTo(release.threshold()) >= 0);
          };
      final boolean heldWhileWriting =
          round.settings().mode() == RoundMode.EXAM
              && (channel == ResultChannel.ANSWERS || channel == ResultChannel.EXPLANATIONS);
      final Optional<Instant> from =
          heldWhileWriting
              ? ruled.flatMap(at -> closing.map(end -> at.isAfter(end) ? at : end))
              : ruled;
      from.ifPresent(at -> opening.put(channel, at));
    }
    return opening;
  }

  /** The parts open at this moment. */
  public static Set<ResultChannel> openParts(
      final ExamRelease release,
      final BigDecimal score,
      final ExamRound round,
      final boolean barred,
      final Instant now) {
    final Set<ResultChannel> open = EnumSet.noneOf(ResultChannel.class);
    openingTimes(release, score, round, barred)
        .forEach(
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

  private static RoundRelease ruleOf(final RoundReleaseRules rules, final ResultChannel channel) {
    return switch (channel) {
      case SCORE -> rules.score();
      case RESPONSES -> rules.responses();
      case ANSWERS -> rules.answers();
      case EXPLANATIONS -> rules.explanations();
    };
  }
}
