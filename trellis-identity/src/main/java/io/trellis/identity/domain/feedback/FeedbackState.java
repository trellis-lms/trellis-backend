package io.trellis.identity.domain.feedback;

/** Where an administrator is with one piece of feedback; any state can follow any other. */
public enum FeedbackState {
  NEW,
  SEEN,
  DONE
}
