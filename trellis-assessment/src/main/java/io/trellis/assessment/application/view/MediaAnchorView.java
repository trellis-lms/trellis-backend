package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;

public record MediaAnchorView(@NotNull String videoId, long startMs, long endMs) {}
