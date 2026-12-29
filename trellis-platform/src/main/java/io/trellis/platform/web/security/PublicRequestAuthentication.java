package io.trellis.platform.web.security;

import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

/**
 * Authenticates a request to a public endpoint: a token that no longer opens a session counts as no
 * token. A browser keeps sending one after it expires or is revoked, and the sign-in pages must
 * still read what anyone may read. A failure to check a token at all stays a failure.
 */
final class PublicRequestAuthentication implements AuthenticationManager {
  private static final String ANONYMOUS_KEY = "public-endpoint";
  private static final String ANONYMOUS_PRINCIPAL = "anonymousUser";
  private static final String ANONYMOUS_AUTHORITY = "ROLE_ANONYMOUS";

  private final AuthenticationManager bearer;

  PublicRequestAuthentication(final AuthenticationManager bearer) {
    this.bearer = bearer;
  }

  @Override
  public Authentication authenticate(final Authentication authentication) {
    try {
      return bearer.authenticate(authentication);
    } catch (AccountStatusException | InvalidBearerTokenException rejected) {
      return new AnonymousAuthenticationToken(
          ANONYMOUS_KEY,
          ANONYMOUS_PRINCIPAL,
          AuthorityUtils.createAuthorityList(ANONYMOUS_AUTHORITY));
    }
  }
}
