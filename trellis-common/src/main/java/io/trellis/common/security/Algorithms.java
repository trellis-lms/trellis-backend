package io.trellis.common.security;

/** JCA algorithm names, written once so the lookup and the message that names it cannot drift. */
public final class Algorithms {
  public static final String SHA_256 = "SHA-256";
  public static final String HMAC_SHA_256 = "HmacSHA256";

  private Algorithms() {}
}
