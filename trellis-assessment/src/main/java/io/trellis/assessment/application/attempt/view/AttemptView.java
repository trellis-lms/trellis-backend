package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.api.dto.AttemptState;
import io.trellis.assessment.api.dto.HandInKind;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * A paper as its student sees it: the questions in the attempt's order and the saved answers, never
 * a key or an explanation.
 *
 * @param serverNow lets the client correct its own clock while it counts down to {@code deadlineAt}
 */
public record AttemptView(
    @NotNull String id,
    @NotNull String roundId,
    int number,
    @NotNull AttemptState state,
    @NotNull Instant startedAt,
    Instant deadlineAt,
    @NotNull Instant serverNow,
    Instant handedInAt,
    HandInKind handInKind,
    int leaveCount,
    Integer leaveLimit,
    boolean requireFullScreen,
    @NotNull List<AttemptSectionView> sections,
    @NotNull List<SavedAnswerView> answers) {}
