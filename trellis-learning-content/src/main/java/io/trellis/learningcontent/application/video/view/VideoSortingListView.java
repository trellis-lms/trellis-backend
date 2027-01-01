package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** The sorting of the videos asked about. */
public record VideoSortingListView(@NotNull List<VideoSortingView> items) {}
