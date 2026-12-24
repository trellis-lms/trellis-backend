package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record SavedAnswerView(
    @NotNull String questionRevisionId,
    @NotNull AnswerResponse response,
    long version,
    @NotNull Instant savedAt) {}
