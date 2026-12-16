package io.trellis.assessment.api.dto;

/** The kinds of item a teacher or learner can author in Release 1. */
public enum ItemType {
  /** One option is correct. */
  SINGLE_CHOICE,
  /** One or more options are correct. */
  MULTIPLE_CHOICE,
  /** A statement that is either true or false. */
  TRUE_FALSE,
  /** A typed answer compared after normalization against the accepted answers. */
  SHORT_ANSWER,
  /** A text with blanks, each with its accepted answers. */
  CLOZE,
  /** Vocabulary or sentence pairs to match, left side to right side. */
  PAIR
}
