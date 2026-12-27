package io.trellis.identity.application.view;

import io.trellis.identity.domain.guide.GuideRole;
import jakarta.validation.constraints.NotNull;

/**
 * One guide the caller has a stored choice for: {@code false} once it was closed or switched off,
 * {@code true} once switched on again. A guide with no entry behaves as it does by default.
 */
public record GuidePreferenceView(
    @NotNull GuideRole role, @NotNull String key, @NotNull boolean enabled) {}
