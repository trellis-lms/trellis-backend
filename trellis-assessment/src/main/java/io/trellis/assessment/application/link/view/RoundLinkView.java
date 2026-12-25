package io.trellis.assessment.application.link.view;

import jakarta.validation.constraints.NotNull;

/** A round's current link, as its teacher reads it. */
public record RoundLinkView(@NotNull String code, boolean enabled) {}
