package io.trellis.app.support;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.identity.api.MailAvailability;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.usecase.mail.ClaimIdentityMailUseCase;
import io.trellis.identity.application.usecase.mail.CompleteIdentityMailUseCase;
import io.trellis.identity.application.usecase.mail.FailUndeliveredIdentityMailUseCase;
import io.trellis.identity.application.usecase.mail.GetOldestIdentityMailWaitUseCase;
import io.trellis.identity.infrastructure.messaging.IdentityMailBacklog;
import io.trellis.identity.infrastructure.messaging.IdentityMailCipher;
import io.trellis.identity.infrastructure.messaging.IdentityMailWorker;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MailWorkerFixture {
  private final ClaimIdentityMailUseCase claim;
  private final CompleteIdentityMailUseCase complete;
  private final FailUndeliveredIdentityMailUseCase fail;
  private final IdentityMailDelivery delivery;
  private final IdentityMailCipher cipher;
  private final GetOldestIdentityMailWaitUseCase oldestWait;
  private final IdentityMailBacklog backlog;
  private final MailAvailability availability;
  private final Clock clock;
  private final MeterRegistry meters;

  public IdentityMailWorker worker() {
    return at(clock.instant());
  }

  // Claim and completion use RequestContext time, including their native SQL predicates.
  public IdentityMailWorker at(final Instant now) {
    return at(now, delivery);
  }

  public IdentityMailWorker at(final Instant now, final IdentityMailDelivery through) {
    return new IdentityMailWorker(
        claim,
        complete,
        fail,
        through,
        cipher,
        oldestWait,
        backlog,
        availability,
        Clock.fixed(now, ZoneOffset.UTC),
        meters);
  }
}
