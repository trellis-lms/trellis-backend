package io.trellis.app.platform.dto.seo;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** What the web renders; no editor and no version. */
public record SeoView(
    @NotNull String googleSiteVerification,
    @NotNull String bingSiteVerification,
    @NotNull List<SeoMetaTag> extraMetaTags,
    @NotNull boolean indexingAllowed,
    @NotNull SeoLocalesBody locales,
    @NotNull String defaultShareImageUrl) {}
