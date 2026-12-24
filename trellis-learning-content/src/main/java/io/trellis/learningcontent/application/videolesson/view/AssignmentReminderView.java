package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record AssignmentReminderView(
    @NotNull String text, @NotNull Instant sentAt, @NotNull int recipientCount) {}
