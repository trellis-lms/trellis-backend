package io.trellis.identity.infrastructure.security;

import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.platform.security.crypto.OpaqueKeys;
import java.security.SecureRandom;
import lombok.RequiredArgsConstructor;

/** Generates bearer secrets and exposes only their deterministic SHA-256 storage hash. */
@RequiredArgsConstructor
public final class SecureTokenCodec implements TokenCodec {
  private static final String ACCESS_PREFIX = "tr_at_";
  private static final String REFRESH_PREFIX = "tr_rt_";
  private static final String ACTION_PREFIX = "tr_ac_";

  private final SecureRandom random;

  @Override
  public SecretToken issue(TokenType type) {
    String raw = prefix(type) + OpaqueKeys.random(random);
    return new SecretToken(raw, hash(raw));
  }

  @Override
  public String hash(String raw) {
    return OpaqueKeys.hash(raw);
  }

  @Override
  public boolean isType(String raw, TokenType type) {
    return raw.startsWith(prefix(type));
  }

  private static String prefix(TokenType type) {
    return switch (type) {
      case ACCESS -> ACCESS_PREFIX;
      case REFRESH -> REFRESH_PREFIX;
      case ACTION -> ACTION_PREFIX;
    };
  }
}
