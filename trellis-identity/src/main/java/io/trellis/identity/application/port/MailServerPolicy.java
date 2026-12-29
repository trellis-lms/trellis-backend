package io.trellis.identity.application.port;

/** Which mail servers this deployment may connect to. */
public interface MailServerPolicy {
  /** Throws for a port or a host that is not allowed, resolving the name to check its addresses. */
  void requireAllowed(String host, int port);

  /** A server without a user name, which only a development profile accepts. */
  boolean allowsAnonymous();
}
