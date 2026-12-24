package io.trellis.learningcontent.domain.review.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The learner's answer to a card, with the grade number FSRS computes with. */
@Getter
@RequiredArgsConstructor
public enum Rating {
  AGAIN(1),
  HARD(2),
  GOOD(3),
  EASY(4);

  private final int grade;
}
