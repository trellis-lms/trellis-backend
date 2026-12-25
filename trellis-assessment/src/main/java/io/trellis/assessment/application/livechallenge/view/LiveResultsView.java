package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LiveResultsView(
    @NotNull List<LivePlayerResultView> players, @NotNull List<LiveQuestionResultView> questions) {}
