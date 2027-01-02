package io.trellis.assessment.api.dto;

/** How a set was practised, which decides who judges an answer and whether the run is scored. */
public enum PracticeRunMode {
  QUIZ,
  RACE,
  /** Recall rated by the learner: nothing is answered. */
  FLASHCARD
}
