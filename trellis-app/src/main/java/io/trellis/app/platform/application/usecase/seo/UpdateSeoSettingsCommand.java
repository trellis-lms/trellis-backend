package io.trellis.app.platform.application.usecase.seo;

import io.trellis.app.platform.domain.seo.SeoSetting;

/** The values as the administrator typed them. */
public record UpdateSeoSettingsCommand(SeoSetting draft, long expectedVersion) {}
