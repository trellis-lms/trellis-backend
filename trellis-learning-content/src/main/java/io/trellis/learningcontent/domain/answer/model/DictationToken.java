package io.trellis.learningcontent.domain.answer.model;

/** A word of the sentence as it was written, or a word the learner added, and how it went. */
public record DictationToken(String text, TokenState state) {}
