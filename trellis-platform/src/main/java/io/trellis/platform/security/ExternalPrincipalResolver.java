package io.trellis.platform.security;

/**
 * Finds the {@code users} row of an externally authenticated principal, creating it on first sight
 * (ADR 0013). Implemented by identity; the platform only declares the seam, so a deployable without
 * an implementation rejects every external token instead of acting on unlinked ids.
 */
@FunctionalInterface
public interface ExternalPrincipalResolver {
  /**
   * @return the id of the principal's {@code users} row
   * @throws org.springframework.security.authentication.BadCredentialsException when the claims are
   *     unusable or the account is not active
   */
  Long resolve(ExternalPrincipal principal);
}
