package io.trellis.app.platform.dto.assignments;

import jakarta.validation.constraints.NotNull;

/** How many lines of the to-do list are in each group. */
public record AssignmentCounts(
    @NotNull long toDo, @NotNull long again, @NotNull long upcoming, @NotNull long done) {}
