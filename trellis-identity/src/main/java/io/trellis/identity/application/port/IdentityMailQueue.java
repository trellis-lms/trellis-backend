package io.trellis.identity.application.port;

import io.trellis.identity.application.view.IdentityMailClaim;
import java.time.Instant;
import java.util.Optional;

public interface IdentityMailQueue {
  Optional<IdentityMailClaim> claim(Instant now);

  /** Gives up on mail that can no longer be sent and returns how many that was. */
  int failUndelivered(Instant now);

  /** When the longest waiting mail that is still to be sent was asked for. */
  Optional<Instant> oldestWaiting();

  void complete(IdentityMailClaim claim, Instant now);
}
