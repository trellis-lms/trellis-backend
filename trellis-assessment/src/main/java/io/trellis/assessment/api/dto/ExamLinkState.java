package io.trellis.assessment.api.dto;

/** What a link leads to now. */
public enum ExamLinkState {
  /** The round is a draft or has not opened. */
  NOT_YET,
  OPEN,
  /** Closed, cancelled or archived. */
  CLOSED
}
