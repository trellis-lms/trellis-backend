package io.trellis.assessment.application.round.view;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** The exam revision a round pins. */
public record RoundExamView(
    @NotNull String questionSetId,
    int revision,
    @NotNull String title,
    int questionCount,
    @NotNull BigDecimal totalPoints) {}
