package io.trellis.assessment.domain.selfstudy.model;

import io.trellis.assessment.domain.grading.model.Share;

/** How one question went. */
public enum MockMark {
  CORRECT,
  PARTIAL,
  WRONG,
  /** An essay, or a question without a key: the learner compares it themself. */
  SELF_CHECK;

  public static MockMark of(final Share share) {
    if (share.earned() == share.of()) {
      return CORRECT;
    }
    return share.earned() == 0 ? WRONG : PARTIAL;
  }
}
