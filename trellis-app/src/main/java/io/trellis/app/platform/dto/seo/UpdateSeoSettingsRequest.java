package io.trellis.app.platform.dto.seo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Shape only; the rules and their limits live in the domain. */
public record UpdateSeoSettingsRequest(
    @NotNull @Size(max = 2000) String googleSiteVerification,
    @NotNull @Size(max = 2000) String bingSiteVerification,
    @NotNull @Size(max = 100) List<@NotNull @Valid SeoMetaTag> extraMetaTags,
    @NotNull Boolean indexingAllowed,
    @NotNull @Valid SeoLocalesBody locales,
    @NotNull @Size(max = 2000) String defaultShareImageUrl,
    @NotNull @Min(1) Long expectedVersion) {}
