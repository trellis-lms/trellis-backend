package io.trellis.platform.security;

import io.trellis.common.context.Actor;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.AbstractAuthenticationToken;

/** Authenticated actor principal shared by native bearer and trusted user delegation. */
public final class ActorBearerAuthenticationToken extends AbstractAuthenticationToken
    implements ActorAuthentication {
  private final Actor actor;
  private final Instant expiresAt;

  public ActorBearerAuthenticationToken(Actor actor) {
    this(actor, null);
  }

  /**
   * @param expiresAt when the bearer token expires, or null when the credential has no expiry
   */
  public ActorBearerAuthenticationToken(Actor actor, Instant expiresAt) {
    super(List.of());
    this.actor = actor;
    this.expiresAt = expiresAt;
    setAuthenticated(true);
  }

  @Override
  public Optional<Instant> expiresAt() {
    return Optional.ofNullable(expiresAt);
  }

  @Override
  public Actor actor() {
    return actor;
  }

  @Override
  public Object getCredentials() {
    return "";
  }

  @Override
  public Object getPrincipal() {
    return actor.id();
  }
}
