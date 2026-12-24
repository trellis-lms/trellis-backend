package io.trellis.assessment.application.round.view;

import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * @param closesAt the planned closing time
 * @param closedAt when it actually stopped taking work, or null while it still may
 */
public record RoundListItemView(
    @NotNull String id,
    long version,
    @NotNull String name,
    @NotNull RoundMode mode,
    @NotNull RoundState state,
    @NotNull RoundAudience audience,
    @NotNull List<RoundClassView> classes,
    int participantCount,
    @NotNull RoundExamView exam,
    Instant opensAt,
    Instant closesAt,
    Instant closedAt,
    Instant dueAt,
    Instant publishedAt,
    @NotNull Instant createdAt) {}
