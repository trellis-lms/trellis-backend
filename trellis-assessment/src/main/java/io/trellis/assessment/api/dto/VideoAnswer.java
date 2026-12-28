package io.trellis.assessment.api.dto;

import java.time.Instant;

/**
 * One sentence of a video answered for good or bad.
 *
 * @param videoTitle the video's own title, never a lesson's; null when unknown
 * @param answerId the id of the stored answer, which makes a replay count once
 * @param sentenceKey the normalized sentence: the same sentence is one mistake
 * @param typed what the student typed, or null for a self-rated exercise
 */
public record VideoAnswer(
    Long userId,
    Long answerId,
    String videoId,
    String videoTitle,
    String language,
    Long transcriptId,
    long startMs,
    long endMs,
    String sentence,
    String sentenceKey,
    String translation,
    MistakeKind kind,
    boolean correct,
    String typed,
    Instant answeredAt) {}
