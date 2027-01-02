package io.trellis.app.platform.dto.seo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record SeoLocalesBody(
    @NotNull @Valid SeoLocaleTextBody vi,
    @NotNull @Valid SeoLocaleTextBody en,
    @NotNull @Valid SeoLocaleTextBody zh) {}
