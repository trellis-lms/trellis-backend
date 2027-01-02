package io.trellis.learningcontent.domain.answer.model;

/** What one step of an alignment did with the expected and the given units. */
public enum StepKind {
  SAME,
  /** Kana typed where the original has kanji, and it is how the line's pieces read them. */
  SPOKEN,
  /**
   * Kana typed where the original has kanji: plausible, but no sure reading to check it against.
   */
  READING,
  REPLACED,
  MISSING,
  EXTRA;

  public boolean matches() {
    return this == SAME || this == SPOKEN || this == READING;
  }
}
