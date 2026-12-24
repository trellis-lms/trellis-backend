package io.trellis.assessment.api.dto;

/** Whether work is still accepted between the due date and the closing time. */
public enum RoundLatePolicy {
  REJECT,
  UNTIL_CLOSE
}
