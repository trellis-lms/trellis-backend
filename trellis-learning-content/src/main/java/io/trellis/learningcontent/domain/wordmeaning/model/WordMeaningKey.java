package io.trellis.learningcontent.domain.wordmeaning.model;

/**
 * What one stored answer is about: a word as it is used in one line, explained in one language.
 *
 * @param word normalised, so that "Tide," and "tide" are one entry
 * @param lineHash a digest of the normalised line; the line itself is not kept
 */
public record WordMeaningKey(
    String word, String lineHash, String sourceLanguage, String targetLanguage) {}
