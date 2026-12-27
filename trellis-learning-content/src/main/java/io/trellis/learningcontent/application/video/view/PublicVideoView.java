package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.LengthBand;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;

/**
 * One video of the public list. Nothing in it says who pasted it.
 *
 * @param language the language to open the transcript in
 * @param spokenLanguage the base language subtag heard in the video, which the list is filtered and
 *     counted by; null while unknown, and then the video is in no language group
 * @param translateTo the translation the stored transcript was asked with; usually null
 * @param captionKindKnown false when nobody can tell how the captions were made; {@code
 *     captionKind} then says nothing
 * @param kind null until sorted, or when the worker could not tell
 * @param durationSeconds null when unknown, and then {@code lengthBand} is too
 * @param learners how many learners have the video in their library
 * @param transcriptId the stored, ready transcript; opening by it asks nothing of a provider
 */
public record PublicVideoView(
    @NotNull String videoId,
    @NotNull String title,
    String channelName,
    Integer durationSeconds,
    @NotNull String language,
    String spokenLanguage,
    String translateTo,
    @NotNull CaptionTrackKind captionKind,
    @NotNull boolean captionKindKnown,
    VideoKind kind,
    WordTopic topic,
    CefrLevel level,
    LengthBand lengthBand,
    @NotNull int learners,
    @NotNull String transcriptId) {}
