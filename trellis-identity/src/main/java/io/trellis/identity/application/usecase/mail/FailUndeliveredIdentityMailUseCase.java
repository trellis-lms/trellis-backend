package io.trellis.identity.application.usecase.mail;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.port.IdentityMailQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FailUndeliveredIdentityMailUseCase {
  private final IdentityMailQueue identityMailQueue;

  @Transactional
  public int execute(final RequestContext ctx) {
    return identityMailQueue.failUndelivered(ctx.requestTime());
  }
}
