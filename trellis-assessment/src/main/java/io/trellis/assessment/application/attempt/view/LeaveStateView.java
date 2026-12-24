package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.api.dto.AttemptState;
import io.trellis.assessment.api.dto.HandInKind;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Where the paper stands after the sent leaves; reaching the limit has handed it in. */
public record LeaveStateView(
    int leaveCount,
    Integer leaveLimit,
    @NotNull AttemptState state,
    Instant handedInAt,
    HandInKind handInKind) {}
