package io.trellis.common.security;

import io.trellis.common.context.Actor;
import java.util.Optional;

/**
 * A rejection raised after the operation already resolved whose account it concerns, such as a
 * refresh presenting the token of a replaced session. The security audit records it under that
 * account rather than the (anonymous) caller, and optionally under a more specific action.
 */
public interface AttributedRejection {

  /** The account the rejected request was resolved to. */
  Actor attributedActor();

  /** The action to record instead of the annotated one; empty keeps the annotated action. */
  default Optional<SecurityAction> attributedAction() {
    return Optional.empty();
  }
}
