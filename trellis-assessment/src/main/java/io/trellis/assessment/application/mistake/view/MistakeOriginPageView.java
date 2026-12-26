package io.trellis.assessment.application.mistake.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One page of the places with a mistake, the latest miss first. */
public record MistakeOriginPageView(
    @NotNull List<MistakeOriginView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total) {}
