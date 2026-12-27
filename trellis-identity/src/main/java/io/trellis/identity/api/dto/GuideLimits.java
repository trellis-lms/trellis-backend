package io.trellis.identity.api.dto;

/**
 * Bounds of the stored guide switches. The server does not know which guides exist: the client owns
 * that list, so a new guide needs no server change and only the shape and the number are bounded.
 */
public final class GuideLimits {
  private GuideLimits() {}

  public static final String KEY_PATTERN = "^[a-z][a-z0-9-]{0,63}$";
  public static final int KEY_LENGTH = 64;
  public static final int MAX_PER_USER = 100;
  public static final int MAX_IMPORT = 20;
}
