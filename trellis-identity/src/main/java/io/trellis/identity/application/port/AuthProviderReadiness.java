package io.trellis.identity.application.port;

/** Whether an external sign-in provider is configured well enough to be used. */
public interface AuthProviderReadiness {

  boolean isGoogleConfigured();
}
