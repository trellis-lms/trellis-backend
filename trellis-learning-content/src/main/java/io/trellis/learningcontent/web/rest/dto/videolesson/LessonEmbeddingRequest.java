package io.trellis.learningcontent.web.rest.dto.videolesson;

import jakarta.validation.constraints.NotNull;

/**
 * @param refused true when the player could not show the video because embedding is turned off,
 *     false after it played
 */
public record LessonEmbeddingRequest(@NotNull Boolean refused) {}
