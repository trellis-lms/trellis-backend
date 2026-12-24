package io.trellis.assessment.application.round.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record RoundReminderView(
    @NotNull String id, @NotNull String text, @NotNull Instant sentAt, int recipientCount) {}
