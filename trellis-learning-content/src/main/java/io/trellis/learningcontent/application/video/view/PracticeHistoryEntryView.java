package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** One answered practice exercise as the learner's history shows it. */
public record PracticeHistoryEntryView(
    @NotNull String id,
    @NotNull String videoId,
    String transcriptId,
    @NotNull String language,
    @NotNull PracticeExerciseKind kind,
    @NotNull long segmentStartMs,
    @NotNull long segmentEndMs,
    @NotNull String sentence,
    @NotNull List<String> answers,
    @NotNull int correctCount,
    @NotNull int totalCount,
    @NotNull int score,
    @NotNull Instant answeredAt) {}
