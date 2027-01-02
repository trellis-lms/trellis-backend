package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** A released question as it is asked: its key stays on the server, which marks each answer. */
public record ReviewGameAskedView(
    @NotNull String prompt, @NotNull List<ReviewGameOptionView> options, String explanation) {}
