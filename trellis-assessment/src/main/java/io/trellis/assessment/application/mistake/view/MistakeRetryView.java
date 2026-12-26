package io.trellis.assessment.application.mistake.view;

import jakarta.validation.constraints.NotNull;

/** How an answer given from the notebook was marked, and the entry as it now is. */
public record MistakeRetryView(@NotNull boolean correct, @NotNull MistakeView entry) {}
