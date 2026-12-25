package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** The {@code data} of {@code answer}. */
public record LiveAnswerCommand(@NotNull Integer position, @NotNull List<String> choices) {}
