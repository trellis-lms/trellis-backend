package io.trellis.app.platform.dto.seo;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** The admin screen's copy; {@code updatedBy} is a display name, null before the first edit. */
public record SeoSettingsView(
    @NotNull String googleSiteVerification,
    @NotNull String bingSiteVerification,
    @NotNull List<SeoMetaTag> extraMetaTags,
    @NotNull boolean indexingAllowed,
    @NotNull SeoLocalesBody locales,
    @NotNull String defaultShareImageUrl,
    @NotNull long version,
    @NotNull Instant updatedAt,
    String updatedBy) {}
