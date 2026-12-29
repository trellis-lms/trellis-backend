package io.trellis.identity.infrastructure.persistence.mail;

import io.trellis.identity.IdentityMailProperties;
import io.trellis.identity.application.port.IdentityMailQueue;
import io.trellis.identity.application.view.IdentityMailClaim;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaIdentityMailQueue implements IdentityMailQueue {
  private final IdentityMailJobRepository jobs;
  private final IdentityMailProperties properties;

  public Optional<IdentityMailClaim> claim(Instant now) {
    jobs.cancelSuperseded(now);
    jobs.clearInvalidTerminalPayloads(now);
    jobs.deleteCompleted(now.minus(Duration.ofDays(1)));

    return jobs.claimable(now, properties.maxAttempts())
        .map(
            job -> {
              job.setAttempts(job.getAttempts() + 1);
              job.setLeaseUntil(now.plus(properties.lease()));
              job.setNextAttemptAt(
                  now.plus(properties.lease())
                      .plus(properties.retryDelay().multipliedBy(job.getAttempts())));

              return new IdentityMailClaim(
                  job.getId(), job.getAttempts(), job.getKeyVersion(), job.getPayload());
            });
  }

  public int failUndelivered(Instant now) {
    return jobs.failUndelivered(now, properties.maxAttempts());
  }

  public Optional<Instant> oldestWaiting() {
    return jobs.oldestWaiting();
  }

  public void complete(IdentityMailClaim claim, Instant now) {
    jobs.complete(claim.id(), claim.attempt(), now);
  }
}
