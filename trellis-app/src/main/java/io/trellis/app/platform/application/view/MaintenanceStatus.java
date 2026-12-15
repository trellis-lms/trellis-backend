package io.trellis.app.platform.application.view;

import java.time.Instant;

/** The maintenance setting as the platform currently holds it; never carries who edited it. */
public record MaintenanceStatus(
    boolean enabled, String title, String message, long version, Instant updatedAt) {}
