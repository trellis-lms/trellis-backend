package io.trellis.identity.infrastructure.security;

import io.trellis.identity.application.port.PasswordHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;

/** BCrypt adapter for the password hashing boundary. */
@RequiredArgsConstructor
public final class BcryptPasswordHasher implements PasswordHasher {
  private final PasswordEncoder encoder;

  @Override
  public String hash(String password) {
    return encoder.encode(password);
  }

  @Override
  public boolean matches(String password, String hash) {
    return encoder.matches(password, hash);
  }
}
