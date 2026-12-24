package io.trellis.app.platform.dto.assignments;

import io.trellis.assessment.api.AssignmentItem;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** A student's to-do list, soonest due first. */
public record AssignmentList(@NotNull List<AssignmentItem> items) {}
