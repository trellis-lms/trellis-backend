package io.trellis.app.platform.dto.seo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SeoLocaleTextBody(
    @NotNull @Size(max = 2000) String title, @NotNull @Size(max = 2000) String description) {}
