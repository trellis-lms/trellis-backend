package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MyLiveResultView(
    @NotNull Integer points,
    Integer rank,
    @NotNull Integer playerCount,
    @NotNull Integer correctCount,
    @NotNull List<LiveQuestionResultView> questions,
    @NotNull List<LiveAnswerResultView> answers) {}
