package io.trellis.learningcontent.domain.answer.model;

/** How a word of a dictation went. */
public enum TokenState {
  CORRECT,
  WRONG,
  MISSING,
  EXTRA,
  /** Written in kana where the sentence has kanji: counted as right, but nothing checked it. */
  UNCHECKED,
  /** The word is right except for its accents; it does not count as right. */
  ACCENT
}
