package io.trellis.assessment.application.gradebook.view;

import io.trellis.assessment.api.dto.HandInStatus;
import io.trellis.assessment.api.dto.PaperStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One student or guest in one round. Its paper is the newest handed-in one while that waits for
 * marking, else the highest fully marked one, the earlier of equals.
 *
 * @param email null for an account without one
 * @param classId the filtered class, else the first by name; null for a student in none
 * @param givenAt when the round was given to its students
 * @param handedInAt when the row's paper, or without one the newest, was handed in
 * @param markingStatus null without a marked or waiting paper
 * @param score null while the paper waits and without a paper
 * @param maxScore what the paper could have scored; null without a paper
 * @param scoreOutOfTen two decimals, half up; null as the score
 * @param attemptId the paper to open, or null
 */
public record GradebookRowView(
    @NotNull String studentId,
    @NotNull String name,
    String email,
    String classId,
    String className,
    @NotNull String roundId,
    @NotNull String roundName,
    @NotNull Instant givenAt,
    Instant dueAt,
    @NotNull HandInStatus handInStatus,
    Instant handedInAt,
    PaperStatus markingStatus,
    BigDecimal score,
    BigDecimal maxScore,
    BigDecimal scoreOutOfTen,
    String attemptId) {}
