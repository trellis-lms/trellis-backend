package io.trellis.identity.application.support;

/**
 * An external principal cannot be used: an unusable claim, or an account that is not active. The
 * edge turns it into an authentication failure; the message never reaches a client.
 */
public final class ExternalPrincipalRejectedException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public ExternalPrincipalRejectedException(final String message) {
    super(message);
  }
}
