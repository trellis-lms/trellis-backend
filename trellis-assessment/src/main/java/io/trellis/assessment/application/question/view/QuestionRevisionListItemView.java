package io.trellis.assessment.application.question.view;

import io.trellis.assessment.api.dto.QuestionType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record QuestionRevisionListItemView(
    int revision,
    @NotNull String revisionId,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull Instant savedAt) {}
