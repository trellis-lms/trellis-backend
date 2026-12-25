package io.trellis.assessment.application.selfstudy.view;

import io.trellis.assessment.api.dto.PracticeQuestionState;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PracticeProgressView(
    Integer best,
    Integer lastChange,
    @NotNull Integer mastered,
    @NotNull Integer total,
    @NotNull List<QuestionProgressView> questions,
    @NotNull List<MissedQuestionView> weak) {

  public record QuestionProgressView(@NotNull String id, @NotNull PracticeQuestionState state) {}

  public record MissedQuestionView(@NotNull String id, @NotNull Integer misses) {}
}
