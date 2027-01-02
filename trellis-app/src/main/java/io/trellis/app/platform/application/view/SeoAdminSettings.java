package io.trellis.app.platform.application.view;

import io.trellis.app.platform.domain.seo.SeoSetting;
import java.time.Instant;

/** What the admin screen reads; the editor appears by name only. */
public record SeoAdminSettings(
    SeoSetting setting, long version, Instant updatedAt, String updatedByName) {}
