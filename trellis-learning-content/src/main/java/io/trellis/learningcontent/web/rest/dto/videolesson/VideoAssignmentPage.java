package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record VideoAssignmentPage(
    @NotNull List<VideoAssignmentView> items, String nextCursor, boolean hasNext) {}
