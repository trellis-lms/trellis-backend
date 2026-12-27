package io.trellis.assessment.domain.attempt.model;

/**
 * Where a timed exam attempt is being written: the login session and the browser it is bound to.
 *
 * @param sessionId the native login session, or null for a guest or an identity-provider caller
 * @param deviceHash the keyed hash of the browser's device token, or null when it never sent one
 * @param recoveryPending a teacher or administrator let the next other session or browser take over
 */
public record AttemptBinding(
    Long attemptId, Long sessionId, String deviceHash, boolean recoveryPending) {
  /** Taken over by {@code writer}; a pending recovery is used up. */
  public AttemptBinding boundTo(final AttemptWriter writer) {
    return new AttemptBinding(attemptId, writer.sessionId(), writer.deviceHash(), false);
  }
}
