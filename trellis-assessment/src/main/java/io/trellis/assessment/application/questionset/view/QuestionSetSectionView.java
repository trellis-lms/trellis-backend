package io.trellis.assessment.application.questionset.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record QuestionSetSectionView(
    @NotNull String title, @NotNull List<QuestionSetItemView> items) {}
