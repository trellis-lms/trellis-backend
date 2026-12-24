package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CreatedAssignmentReminderView(
    @NotNull String id, @NotNull int recipientCount, @NotNull Instant sentAt) {}
