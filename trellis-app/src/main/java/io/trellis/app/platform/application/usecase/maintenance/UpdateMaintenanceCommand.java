package io.trellis.app.platform.application.usecase.maintenance;

/** A new maintenance setting submitted by an administrator. */
public record UpdateMaintenanceCommand(
    boolean enabled, String title, String message, long expectedVersion) {}
