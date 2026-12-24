package io.trellis.learningcontent.application.review.usecase.saving;

/**
 * A sentence of a video saved as a card.
 *
 * @param spokenInVideo false when the transcript is a translation, so the video's sound is not the
 *     sentence
 */
public record SaveSentenceCommand(
    String videoId,
    String transcriptId,
    Long startMs,
    Long endMs,
    String sentence,
    String translation,
    String language,
    String videoTitle,
    Boolean spokenInVideo) {}
