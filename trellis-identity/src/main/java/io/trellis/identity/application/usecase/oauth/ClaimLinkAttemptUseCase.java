package io.trellis.identity.application.usecase.oauth;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.OAuthLinkRequestRepository;
import io.trellis.identity.application.port.OAuthLinkRequestRepository.LinkRequest;
import io.trellis.identity.application.support.OAuthLinkPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Counts an attempt in a transaction of its own, so a wrong password stays counted, for {@link
 * LinkOAuthIdentityUseCase} only.
 */
@Service
@RequiredArgsConstructor
public class ClaimLinkAttemptUseCase {
  private final OAuthLinkRequestRepository linkRequests;

  @Transactional
  public LinkRequest execute(final RequestContext ctx, final String tokenHash) {
    return linkRequests
        .claimAttempt(tokenHash, OAuthLinkPolicy.MAX_ATTEMPTS, ctx.requestTime())
        .orElseThrow(IdentityErrors::oauthLinkTokenInvalid);
  }
}
