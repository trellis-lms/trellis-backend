package io.trellis.app.platform.application.view;

import java.time.Duration;

/** Configured retention metadata, independent of its HTTP representation. */
public record AuditSettings(Duration retention, boolean purgeEnabled) {}
