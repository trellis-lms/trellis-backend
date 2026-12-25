package io.trellis.assessment.web.rest.dto.live;

import io.trellis.assessment.api.live.LiveSettings;
import jakarta.validation.constraints.NotNull;

/**
 * @param settings absent, or any part of it absent, takes 20 seconds, speed points and a
 *     leaderboard
 * @param confirmExamInUse create it although a scheduled or open round uses the exam
 */
public record CreateLiveChallengeRequest(
    @NotNull String classId,
    @NotNull String examId,
    LiveSettings settings,
    Boolean confirmExamInUse) {}
