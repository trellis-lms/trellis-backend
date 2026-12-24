package io.trellis.assessment.application.grading.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ResultSectionView(
    @NotNull String title, @NotNull List<ResultQuestionView> questions) {}
