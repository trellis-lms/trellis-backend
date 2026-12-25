package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;

/** The groups a video is sorted into; a null one was not clear. */
public record VideoGroupsView(
    @NotNull String videoId, VideoKind kind, WordTopic topic, CefrLevel level) {}
