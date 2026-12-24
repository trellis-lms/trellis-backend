package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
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
    String paperHeader) {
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
        paperHeader);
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
