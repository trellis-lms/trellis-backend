package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MockExamPageView(
    @NotNull List<MockExamListItemView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total) {}
