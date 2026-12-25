package io.trellis.app.platform.dto.assignments;

import io.trellis.assessment.api.AssignmentItem;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AssignmentPage(
    @NotNull List<AssignmentItem> items, String nextCursor, boolean hasNext) {}
