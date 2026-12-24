package io.trellis.assessment.application.attempt.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record AnswerResultsView(
    @NotNull List<AnswerResultView> items, Instant deadlineAt, @NotNull Instant serverNow) {}
