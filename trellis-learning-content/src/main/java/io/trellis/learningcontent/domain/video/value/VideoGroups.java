package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;

/** What a video was sorted into; each is null when it was not clear. */
public record VideoGroups(VideoKind kind, WordTopic topic, CefrLevel level) {}
