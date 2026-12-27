package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Every stored guide choice of the caller. */
public record GuidePreferencesView(@NotNull List<GuidePreferenceView> items) {}
