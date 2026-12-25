package io.trellis.assessment.application.livechallenge.view;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.dto.LiveChallengeState;
import io.trellis.assessment.api.live.LiveSettings;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record LiveChallengeHeadView(
    @NotNull String id,
    @NotNull String classId,
    String className,
    @NotNull String teacherName,
    @NotNull String examId,
    @NotNull String examTitle,
    @NotNull LiveSettings settings,
    @NotNull LiveChallengeState state,
    @NotNull LiveChallengePhase phase,
    @NotNull Integer position,
    @NotNull Integer questionCount,
    @NotNull Integer skippedCount,
    @NotNull Integer playerCount,
    @NotNull Instant createdAt,
    Instant startedAt,
    Instant finishedAt) {}
