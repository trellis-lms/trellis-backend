package io.trellis.learningcontent.web.rest.dto.videolesson;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param studentIds who to remind; left out, everyone who can still do the lesson. An empty list is
 *     not the same: it names nobody and is refused
 */
public record RemindVideoAssignmentRequest(List<String> studentIds, @NotNull String text) {}
