package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.CaptionTrackKind;

/**
 * The caption track the segments came from.
 *
 * @param sourceLanguage the track's own language tag, which can be narrower than the requested one
 * @param kindKnown false when the source could not tell how the track was made; {@code kind} is
 *     then {@code MANUAL} only so that it is never taken as evidence of the spoken language
 */
public record CaptionTrack(CaptionTrackKind kind, String sourceLanguage, boolean kindKnown) {}
