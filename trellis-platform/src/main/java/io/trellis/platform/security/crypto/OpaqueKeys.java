package io.trellis.platform.security.crypto;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.security.Algorithms;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Secrets a caller is given once and shows again: 32 random bytes as URL-safe text, of which only
 * the SHA-256 is stored. They have the entropy that makes a plain, unsalted hash enough.
 */
public final class OpaqueKeys {
  private static final int BYTES = 32;

  private OpaqueKeys() {}

  public static String random(final SecureRandom random) {
    final byte[] bytes = new byte[BYTES];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  /** The stored form: 64 hex characters. */
  public static String hash(final String key) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance(Algorithms.SHA_256)
                  .digest(key.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException error) {
      throw new IllegalStateException(
          CommonMessages.MANDATORY_ON_EVERY_JVM.formatted(Algorithms.SHA_256), error);
    }
  }
}
