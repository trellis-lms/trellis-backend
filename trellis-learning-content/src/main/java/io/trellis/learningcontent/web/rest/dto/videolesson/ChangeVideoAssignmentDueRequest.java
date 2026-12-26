package io.trellis.learningcontent.web.rest.dto.videolesson;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record ChangeVideoAssignmentDueRequest(@NotNull Instant dueAt) {}
