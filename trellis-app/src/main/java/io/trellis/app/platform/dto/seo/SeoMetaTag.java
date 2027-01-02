package io.trellis.app.platform.dto.seo;

import io.trellis.app.platform.domain.seo.MetaTagAttribute;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SeoMetaTag(
    @NotNull MetaTagAttribute attribute,
    @NotNull @Size(max = 200) String key,
    @NotNull @Size(max = 2000) String content) {}
