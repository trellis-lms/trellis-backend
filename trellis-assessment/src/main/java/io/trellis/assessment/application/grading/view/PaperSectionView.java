package io.trellis.assessment.application.grading.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PaperSectionView(@NotNull String title, @NotNull List<PaperQuestionView> questions) {}
