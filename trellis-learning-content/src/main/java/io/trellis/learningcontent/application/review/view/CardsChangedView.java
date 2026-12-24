package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;

/** How many of the chosen cards a bulk change touched; gone or foreign cards are skipped. */
public record CardsChangedView(@NotNull int changed) {}
