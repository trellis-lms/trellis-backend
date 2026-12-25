package io.trellis.learningcontent.domain.video.value;

/**
 * A word of the transcript worth learning, with its meaning in the translation's language.
 *
 * @param lineIndex the zero-based transcript segment the word was picked from
 */
public record TranscriptWord(String word, String meaning, int lineIndex) {}
