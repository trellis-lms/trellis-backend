package io.trellis.assessment.domain.attempt.policy;

import io.trellis.assessment.domain.attempt.model.AttemptBinding;
import io.trellis.assessment.domain.attempt.model.AttemptWriter;
import java.util.Objects;

/** What a request from {@code writer} may do with a bound paper. */
public final class BindingPolicy {
  public enum Decision {
    KEEP,
    /** The paper had no browser or session yet, and takes this one. */
    ADOPT,
    SESSION_REBOUND,
    RECOVERED,
    REFUSE
  }

  private BindingPolicy() {}

  public static Decision decide(final AttemptBinding binding, final AttemptWriter writer) {
    final boolean sameSession = Objects.equals(binding.sessionId(), writer.sessionId());
    final boolean sameDevice = Objects.equals(binding.deviceHash(), writer.deviceHash());
    if (sameSession && sameDevice) {
      return Decision.KEEP;
    }
    if (binding.recoveryPending()) {
      return Decision.RECOVERED;
    }
    if (binding.deviceHash() != null) {
      return sameDevice ? Decision.SESSION_REBOUND : Decision.REFUSE;
    }
    // No browser was ever seen, so only the login session can vouch for the request.
    return sameSession || binding.sessionId() == null ? Decision.ADOPT : Decision.REFUSE;
  }
}
