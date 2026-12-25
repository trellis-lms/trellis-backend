package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** How many listed videos carry one value of a filter. */
public record FacetCountView(@NotNull String value, @NotNull long count) {}
