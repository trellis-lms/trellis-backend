package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundRelease;
import io.trellis.assessment.api.dto.StatementScoring;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Everything the teacher chooses for a round. Times are cut to the precision the database keeps and
 * the audience ids are sorted, so two equal settings compare equal after a round trip.
 *
 * @param classIds the classes, when the audience is whole classes
 * @param studentIds the chosen students, otherwise
 * @param statementScoring how a true/false group is marked; null only in settings a teacher sent
 *     without it, before they are completed
 * @param releaseAtHandIn whether results open as a paper is handed in; null as above
 */
public record RoundSettings(
    String name,
    RoundMode mode,
    RoundAudience audience,
    List<Long> classIds,
    List<Long> studentIds,
    Instant opensAt,
    Instant closesAt,
    Instant dueAt,
    RoundLatePolicy latePolicy,
    Integer durationMinutes,
    Integer maxAttempts,
    boolean shuffleQuestions,
    boolean shuffleOptions,
    boolean requireFullScreen,
    Integer leaveLimit,
    RoundReleaseRules release,
    BigDecimal threshold,
    boolean hideIncorrectAnswers,
    RichDocument instructions,
    RichDocument notice,
    String paperHeader,
    StatementScoring statementScoring,
    Boolean releaseAtHandIn) {
  public RoundSettings {
    name = name == null ? "" : name.strip();
    paperHeader = paperHeader == null || paperHeader.isBlank() ? null : paperHeader.strip();
    classIds = classIds == null ? List.of() : classIds.stream().distinct().sorted().toList();
    studentIds = studentIds == null ? List.of() : studentIds.stream().distinct().sorted().toList();
    opensAt = precise(opensAt);
    closesAt = precise(closesAt);
    dueAt = precise(dueAt);
    threshold = threshold == null ? BigDecimal.ZERO : threshold.stripTrailingZeros();
    instructions = instructions == null ? RichDocument.empty() : instructions;
    notice = notice == null ? RichDocument.empty() : notice;
  }

  public RoundSettings openingAt(final Instant instant) {
    return new RoundSettings(
        name,
        mode,
        audience,
        classIds,
        studentIds,
        instant,
        closesAt,
        dueAt,
        latePolicy,
        durationMinutes,
        maxAttempts,
        shuffleQuestions,
        shuffleOptions,
        requireFullScreen,
        leaveLimit,
        release,
        threshold,
        hideIncorrectAnswers,
        instructions,
        notice,
        paperHeader,
        statementScoring,
        releaseAtHandIn);
  }

  /**
   * A new round's choices where the teacher made none: practice opens its results at once, and an
   * exam shows right and wrong when it shows its score.
   */
  public RoundSettings withDefaultScoring() {
    return withScoring(
        StatementScoring.ALL_OR_NOTHING,
        mode == RoundMode.PRACTICE,
        mode == RoundMode.EXAM ? release.score() : RoundRelease.NEVER);
  }

  /** An edit that leaves a choice out keeps the round's current one. */
  public RoundSettings withScoringOf(final RoundSettings current) {
    return withScoring(current.statementScoring, current.releaseAtHandIn, current.release.marks());
  }

  /** Whether a paper handed in at that moment missed the due date. */
  public boolean late(final Instant handedInAt) {
    return dueAt != null && handedInAt != null && handedInAt.isAfter(dueAt);
  }

  private RoundSettings withScoring(
      final StatementScoring scoringIfNone,
      final Boolean releaseIfNone,
      final RoundRelease marksIfNone) {
    return new RoundSettings(
        name,
        mode,
        audience,
        classIds,
        studentIds,
        opensAt,
        closesAt,
        dueAt,
        latePolicy,
        durationMinutes,
        maxAttempts,
        shuffleQuestions,
        shuffleOptions,
        requireFullScreen,
        leaveLimit,
        release.marks() == null ? release.withMarks(marksIfNone) : release,
        threshold,
        hideIncorrectAnswers,
        instructions,
        notice,
        paperHeader,
        statementScoring == null ? scoringIfNone : statementScoring,
        releaseAtHandIn == null ? releaseIfNone : releaseAtHandIn);
  }

  /** Given to nobody by name: only the round's link leads to it. */
  public boolean linkOnly() {
    return audience == RoundAudience.LINK;
  }

  public boolean sameAudience(final RoundSettings other) {
    return audience == other.audience
        && classIds.equals(other.classIds)
        && studentIds.equals(other.studentIds);
  }

  private static Instant precise(final Instant instant) {
    return instant == null ? null : instant.truncatedTo(ChronoUnit.MICROS);
  }
}
