package io.trellis.learningcontent.domain.wordmeaning.model;

/** One meaning offered to the model, and the entry it comes from. */
public record Sense(DictionaryEntry entry, String gloss) {}
