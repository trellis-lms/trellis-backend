package io.trellis.identity.application.usecase.oauth;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.OAuthLinkRequestRepository;
import io.trellis.identity.application.port.OAuthLinkRequestRepository.LinkRequest;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.support.OAuthLinkPolicy;
import io.trellis.identity.domain.token.TokenType;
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
  private final TokenCodec tokenCodec;

  @Transactional
  public LinkRequest execute(final RequestContext ctx, final String linkToken) {
    if (!tokenCodec.isType(linkToken, TokenType.ACTION)) {
      throw IdentityErrors.oauthLinkTokenInvalid();
    }
    return linkRequests
        .claimAttempt(tokenCodec.hash(linkToken), OAuthLinkPolicy.MAX_ATTEMPTS, ctx.requestTime())
        .orElseThrow(IdentityErrors::oauthLinkTokenInvalid);
  }
}
