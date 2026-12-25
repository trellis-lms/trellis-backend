package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One numbered page of the hidden videos, the latest hidden first. */
public record HiddenVideoPageView(
    @NotNull List<HiddenVideoView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total) {}
