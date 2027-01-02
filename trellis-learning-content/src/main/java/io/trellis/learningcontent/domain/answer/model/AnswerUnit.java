package io.trellis.learningcontent.domain.answer.model;

/**
 * A comparable piece of a key (a word, or a character) and the source range it was written in.
 * {@code said} is the piece as typed when a number in words was written in digits for the
 * comparison, otherwise null.
 */
public record AnswerUnit(String text, int from, int to, String said) {}
