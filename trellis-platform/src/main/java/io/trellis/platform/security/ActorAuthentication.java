package io.trellis.platform.security;

import io.trellis.common.context.Actor;
import java.time.Instant;
import java.util.Optional;

/** Authentication result that carries the actor constructed exactly once for the request. */
public interface ActorAuthentication {
  Actor actor();

  /**
   * When the credential that authenticated this request stops being valid, or empty when it carries
   * no expiry of its own. A response that outlives the request must not outlive this.
   */
  default Optional<Instant> expiresAt() {
    return Optional.empty();
  }
}
