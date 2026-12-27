package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Everything one game needs; bounded by the size of a paper. */
public record ReviewGameDeckView(
    @NotNull ReviewGameView game, @NotNull List<ReviewGameQuestionView> questions) {}
