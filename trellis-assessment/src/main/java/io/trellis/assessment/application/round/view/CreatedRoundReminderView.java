package io.trellis.assessment.application.round.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CreatedRoundReminderView(
    @NotNull String id, int recipientCount, @NotNull Instant sentAt) {}
