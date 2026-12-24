package io.trellis.learningcontent.domain.review.model;

/**
 * Who set a word's topic. Automatic sorting may only ever touch {@link #AUTOMATIC} rows, so the
 * learner's own choice, also "no topic", is never overwritten.
 */
public enum TopicChoice {
  AUTOMATIC,
  LEARNER
}
