package io.trellis.identity.application.view;

import io.trellis.identity.domain.mail.MailTestOutcome;
import jakarta.validation.constraints.NotNull;

public record MailTestResult(@NotNull MailTestOutcome outcome) {}
