package io.trellis.identity.application.port;

import java.util.Optional;

/** Adaptive password hashing boundary. */
public interface PasswordHasher {
  String hash(String password);

  /** Hashes only if it can start at once; empty when hashing is at its cap. */
  Optional<String> tryHash(String password);

  boolean matches(String password, String hash);

  /** Whether the stored hash was made with another cost than the configured one. */
  boolean needsRehash(String hash);
}
