package io.trellis.app.platform.application.view;

import io.trellis.app.platform.domain.seo.SeoSetting;
import java.time.Instant;

/** The setting with its stored revision; {@code updatedBy} is a {@code users.id} or null. */
public record StoredSeoSetting(
    SeoSetting setting, long version, Instant updatedAt, Long updatedBy) {}
