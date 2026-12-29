package io.trellis.identity.application.view;

import io.swagger.v3.oas.annotations.media.Schema;
import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.MailTestOutcome;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** The mail server setting as an administrator reads it. It never holds the password. */
public record MailSettingsView(
    @Schema(description = "Whether a setting is stored.") @NotNull boolean configured,
    @Schema(description = "Whether account mail can be sent at all.") @NotNull
        boolean mailAvailable,
    String host,
    Integer port,
    MailSecurity security,
    String username,
    @NotNull boolean passwordSet,
    Instant passwordChangedAt,
    String fromName,
    String fromAddress,
    @NotNull long version,
    Instant updatedAt,
    @Schema(description = "Name of the administrator who saved it.") String updatedByName,
    Instant lastTestAt,
    MailTestOutcome lastTestOutcome) {}
