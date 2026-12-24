package io.trellis.assessment.application.round.view;

import io.trellis.assessment.api.dto.RoundState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * A round as its teacher reads it.
 *
 * @param state judged by the clock at the time of the answer
 * @param version the ETag to send back in {@code If-Match}
 * @param participantCount the students in the round, each once
 * @param startedCount how many have started; above zero, several settings are fixed and an edit
 *     needs a reason
 * @param reminders newest first
 */
public record RoundView(
    @NotNull String id,
    long version,
    @NotNull RoundState state,
    @NotNull RoundExamView exam,
    @NotNull RoundSettingsView settings,
    @NotNull List<RoundClassView> classes,
    int participantCount,
    int startedCount,
    int takingCount,
    @NotNull List<RoundReminderView> reminders,
    Instant publishedAt,
    Instant closedAt,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt) {}
