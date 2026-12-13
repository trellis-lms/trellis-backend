package io.trellis.identity.application.view;

import java.time.Instant;

/** The current singleton settings row as the read side sees it; not published in OpenAPI. */
public record AuthMethodSettingsCurrentView(
    AuthMethodsView authMethods, long revision, Instant updatedAt, String updatedBy) {}
