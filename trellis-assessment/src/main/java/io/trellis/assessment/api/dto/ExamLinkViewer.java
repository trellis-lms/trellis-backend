package io.trellis.assessment.api.dto;

/** Who is looking at a link. */
public enum ExamLinkViewer {
  /** The teacher who gave the round; they only preview. */
  OWNER,
  /** Someone without a seat yet. */
  NEW,
  /** Someone who already reaches the round. */
  SEATED
}
