package io.trellis.identity.web.rest.dto.guide;

import jakarta.validation.constraints.NotNull;

/** Switches one guide on or off. */
public record SetGuidePreferenceRequest(@NotNull Boolean enabled) {}
