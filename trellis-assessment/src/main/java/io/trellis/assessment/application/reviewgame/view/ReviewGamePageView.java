package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ReviewGamePageView(
    @NotNull List<ReviewGameView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total) {}
