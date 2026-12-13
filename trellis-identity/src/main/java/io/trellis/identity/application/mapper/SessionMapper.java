package io.trellis.identity.application.mapper;

import io.trellis.common.context.Actor;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.application.view.IssuedSession;

/** Maps freshly issued secrets and the owning account to the session result. */
public final class SessionMapper {
  private SessionMapper() {}

  public static AuthTokens toAuthTokens(
      final SecretToken accessToken,
      final SecretToken refreshToken,
      final boolean previousSessionReplaced) {
    return new AuthTokens(accessToken.raw(), refreshToken.raw(), previousSessionReplaced);
  }

  public static IssuedSession toIssuedSession(
      final Actor account, final Long sessionId, final AuthTokens tokens) {
    return new IssuedSession(account, sessionId, tokens);
  }
}
