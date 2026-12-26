package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.LengthBand;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;

/** What narrows the public list; a null value narrows nothing. */
public record PublicVideoFilter(
    String search,
    SpokenLanguage language,
    VideoKind kind,
    WordTopic topic,
    CefrLevel level,
    LengthBand length,
    CaptionTrackKind captionKind) {}
