package io.trellis.learningcontent.web.rest.dto.videolesson;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RemindVideoAssignmentRequest(
    @NotNull List<String> studentIds, @NotNull String text) {}
