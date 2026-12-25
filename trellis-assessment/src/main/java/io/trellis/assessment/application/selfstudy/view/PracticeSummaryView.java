package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;

public record PracticeSummaryView(
    @NotNull Integer sets, @NotNull Integer mastered, @NotNull Integer total) {}
