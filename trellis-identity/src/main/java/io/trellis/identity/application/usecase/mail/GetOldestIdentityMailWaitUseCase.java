package io.trellis.identity.application.usecase.mail;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.port.IdentityMailQueue;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How long the oldest account mail still to be sent has been waiting; zero when none is. */
@Service
@RequiredArgsConstructor
public class GetOldestIdentityMailWaitUseCase {
  private final IdentityMailQueue identityMailQueue;

  @Transactional(readOnly = true)
  public Duration execute(final RequestContext ctx) {
    return identityMailQueue
        .oldestWaiting()
        .map(since -> Duration.between(since, ctx.requestTime()))
        .orElse(Duration.ZERO);
  }
}
