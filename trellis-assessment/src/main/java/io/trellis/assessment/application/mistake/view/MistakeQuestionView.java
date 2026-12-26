package io.trellis.assessment.application.mistake.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** A question with its key: only ever built for one whose key is open to the student. */
public record MistakeQuestionView(
    @NotNull String prompt,
    @NotNull List<MistakeOptionView> options,
    @NotNull List<String> accepted,
    String explanation) {}
