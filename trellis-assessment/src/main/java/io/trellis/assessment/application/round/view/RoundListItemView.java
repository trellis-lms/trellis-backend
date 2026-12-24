package io.trellis.assessment.application.round.view;

import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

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
    Instant dueAt,
    Instant publishedAt,
    @NotNull Instant createdAt) {}
