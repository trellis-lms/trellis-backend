package io.trellis.identity.application.usecase.settings;

/**
 * New platform toggles submitted by an administrator.
 *
 * @param selfTeaching null keeps the stored value
 */
public record UpdateAuthMethodSettingsCommand(
    Boolean password, Boolean google, Boolean selfTeaching, Long expectedRevision, String reason) {}
