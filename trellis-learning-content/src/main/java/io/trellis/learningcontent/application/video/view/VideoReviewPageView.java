package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One page of the listed videos whose sorting an admin should look at. */
public record VideoReviewPageView(
    @NotNull List<PublicVideoView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total) {}
