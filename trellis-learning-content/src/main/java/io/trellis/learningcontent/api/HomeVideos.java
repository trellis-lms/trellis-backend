package io.trellis.learningcontent.api;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param continueWatching the video opened last, or null when the library is empty
 * @param recent the videos opened before it, newest first
 */
public record HomeVideos(HomeVideo continueWatching, @NotNull List<HomeVideo> recent) {}
