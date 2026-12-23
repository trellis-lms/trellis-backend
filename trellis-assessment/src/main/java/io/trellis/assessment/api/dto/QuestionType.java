package io.trellis.assessment.api.dto;

/** The kind of a question, which decides the shape of its content and answer key. */
public enum QuestionType {
  SINGLE_CHOICE,
  MULTIPLE_CHOICE,
  TRUE_FALSE,
  TRUE_FALSE_GROUP,
  SHORT_ANSWER,
  PAIR,
  ORDERING,
  /** No answer key: a teacher grades it by hand. */
  ESSAY
}
