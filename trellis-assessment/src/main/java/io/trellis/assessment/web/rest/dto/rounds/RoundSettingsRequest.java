package io.trellis.assessment.web.rest.dto.rounds;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.round.model.RoundReleaseRules;
import io.trellis.assessment.domain.round.model.RoundSettings;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * The settings a teacher sends; an absent switch is off, an absent number means no limit. Absent
 * {@code statementScoring}, {@code releaseAtHandIn} and {@code release.marks} take the round's
 * default when it is created and keep the current value when it is changed. Rules are checked below
 * the API, except that a fraction is refused here instead of being cut off.
 */
public record RoundSettingsRequest(
    @NotNull String name,
    @NotNull RoundMode mode,
    @NotNull RoundAudience audience,
    List<String> classIds,
    List<String> studentIds,
    Instant opensAt,
    Instant closesAt,
    Instant dueAt,
    @NotNull RoundLatePolicy latePolicy,
    @Digits(integer = 9, fraction = 0) BigDecimal durationMinutes,
    @Digits(integer = 9, fraction = 0) BigDecimal maxAttempts,
    Boolean shuffleQuestions,
    Boolean shuffleOptions,
    Boolean requireFullScreen,
    @Digits(integer = 9, fraction = 0) BigDecimal leaveLimit,
    @NotNull RoundReleaseRules release,
    BigDecimal threshold,
    Boolean hideIncorrectAnswers,
    RichDocument instructions,
    RichDocument notice,
    String paperHeader,
    StatementScoring statementScoring,
    Boolean releaseAtHandIn) {
  public RoundSettings toSettings() {
    return new RoundSettings(
        name,
        mode,
        audience,
        toIds(classIds),
        toIds(studentIds),
        opensAt,
        closesAt,
        dueAt,
        latePolicy,
        toNumber(durationMinutes),
        toNumber(maxAttempts),
        Boolean.TRUE.equals(shuffleQuestions),
        Boolean.TRUE.equals(shuffleOptions),
        Boolean.TRUE.equals(requireFullScreen),
        toNumber(leaveLimit),
        release,
        threshold,
        Boolean.TRUE.equals(hideIncorrectAnswers),
        instructions,
        notice,
        paperHeader,
        statementScoring,
        releaseAtHandIn);
  }

  private static Integer toNumber(final BigDecimal whole) {
    return whole == null ? null : whole.intValueExact();
  }

  /** A text that is no id becomes one nobody has, so it is reported like any unknown id. */
  private static List<Long> toIds(final List<String> ids) {
    return ids == null ? List.of() : ids.stream().map(id -> Caller.parseId(id).orElse(0L)).toList();
  }
}
