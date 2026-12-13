package io.trellis.identity.application.support;

import io.trellis.common.context.Actor;
import io.trellis.common.error.TrellisException;
import io.trellis.common.security.AttributedRejection;

/**
 * A rejection raised once a refresh token has been resolved to its account, so the security event
 * names that account instead of the anonymous caller. Code and message are the wrapped rejection's.
 */
public class AccountRejection extends TrellisException implements AttributedRejection {
  private final transient Actor account;

  public AccountRejection(final TrellisException rejection, final Actor account) {
    super(rejection.errorCode(), rejection.getMessage(), rejection.properties(), null);
    this.account = account;
  }

  @Override
  public Actor attributedActor() {
    return account;
  }
}
