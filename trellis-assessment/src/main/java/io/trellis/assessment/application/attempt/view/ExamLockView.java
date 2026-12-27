package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.api.dto.ExamLockState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * A running timed paper that is bound to a login and browser.
 *
 * @param attemptId what a recovery is asked for
 * @param studentId whose paper it is; null for a guest
 * @param classNames the student's classes that were given the round
 * @param recoverable whether the caller may allow the paper to move
 */
public record ExamLockView(
    @NotNull String attemptId,
    String studentId,
    @NotNull Boolean guest,
    @NotNull String personName,
    @NotNull String roundId,
    @NotNull String roundName,
    @NotNull List<String> classNames,
    @NotNull Instant startedAt,
    @NotNull Instant deadlineAt,
    @NotNull ExamLockState state,
    @NotNull Boolean recoverable) {}
