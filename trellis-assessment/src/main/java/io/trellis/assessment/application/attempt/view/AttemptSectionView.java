package io.trellis.assessment.application.attempt.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AttemptSectionView(
    @NotNull String title, @NotNull List<AttemptQuestionView> questions) {}
