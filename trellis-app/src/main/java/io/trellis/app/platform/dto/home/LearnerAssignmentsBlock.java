package io.trellis.app.platform.dto.home;

import io.trellis.assessment.api.AssignmentItem;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param toDo work to do now, of which {@code toDoItems} are due soonest
 * @param upcoming work not open yet, of which {@code upcomingItems} come soonest
 * @param videosDone video lessons finished
 */
public record LearnerAssignmentsBlock(
    long toDo,
    @NotNull List<AssignmentItem> toDoItems,
    long upcoming,
    @NotNull List<AssignmentItem> upcomingItems,
    long videosDone) {}
