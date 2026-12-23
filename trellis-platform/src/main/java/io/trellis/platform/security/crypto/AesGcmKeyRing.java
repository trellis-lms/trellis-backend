package io.trellis.platform.security.crypto;

import io.trellis.platform.error.PlatformMessages;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-GCM over a ring of named keys: the active key seals and any listed key opens. What the
 * value is bound to (the AAD) is the caller's, so each use keeps its own stored format.
 */
public final class AesGcmKeyRing {
  private static final String ALGORITHM = "AES/GCM/NoPadding";
  private static final String KEY_ALGORITHM = "AES";
  private static final String KEY_SEPARATOR = ":";
  private static final int KEY_BYTES = 32;
  private static final int NONCE_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final int MAX_KEY_ID_LENGTH = 40;

  /** A sealed value and the id of the key that sealed it. */
  public record Sealed(String keyId, byte[] nonce, byte[] ciphertext) {}

  private final SecureRandom random;
  private final Map<String, SecretKey> keys;
  private final String activeKeyId;

  private AesGcmKeyRing(
      final String activeKeyId, final Map<String, SecretKey> keys, final SecureRandom random) {
    if (!keys.containsKey(activeKeyId)) {
      throw new IllegalStateException(PlatformMessages.KEY_RING_ACTIVE_MISSING);
    }
    this.activeKeyId = activeKeyId;
    this.keys = keys;
    this.random = random;
  }

  /** Each entry is {@code <key id>:<Base64 of 32 random bytes>}. */
  public static AesGcmKeyRing parse(final String activeKeyId, final List<String> entries) {
    final Map<String, SecretKey> parsed = new HashMap<>();
    for (final String entry : entries) {
      final String[] parts = entry.strip().split(KEY_SEPARATOR, -1);
      if (parts.length != 2 || parts[0].isEmpty() || parts[0].length() > MAX_KEY_ID_LENGTH) {
        throw new IllegalStateException(PlatformMessages.KEY_RING_ENTRY_INVALID);
      }
      if (parsed.put(parts[0], key(decode(parts[1]))) != null) {
        throw new IllegalStateException(PlatformMessages.KEY_RING_ENTRY_INVALID);
      }
    }
    return new AesGcmKeyRing(activeKeyId, Map.copyOf(parsed), new SecureRandom());
  }

  /** A ring of one key, for a use that is configured with a single key and its version. */
  public static AesGcmKeyRing single(
      final String keyId, final byte[] key, final SecureRandom random) {
    return new AesGcmKeyRing(keyId, Map.of(keyId, key(key)), random);
  }

  public boolean holds(final String keyId) {
    return keys.containsKey(keyId);
  }

  /** {@code binding} receives the sealing key's id, so the AAD can name it. */
  public Sealed seal(final byte[] plaintext, final Function<String, String> binding)
      throws GeneralSecurityException {
    final byte[] nonce = new byte[NONCE_BYTES];
    random.nextBytes(nonce);

    final Cipher cipher =
        cipher(Cipher.ENCRYPT_MODE, keys.get(activeKeyId), nonce, binding.apply(activeKeyId));
    return new Sealed(activeKeyId, nonce, cipher.doFinal(plaintext));
  }

  /** The key id must be one the ring {@link #holds}. */
  public byte[] open(final Sealed sealed, final String binding) throws GeneralSecurityException {
    final SecretKey key = keys.get(sealed.keyId());
    if (key == null || sealed.nonce().length != NONCE_BYTES) {
      throw new GeneralSecurityException(PlatformMessages.KEY_RING_VALUE_UNREADABLE);
    }
    return cipher(Cipher.DECRYPT_MODE, key, sealed.nonce(), binding).doFinal(sealed.ciphertext());
  }

  private static Cipher cipher(
      final int mode, final SecretKey key, final byte[] nonce, final String binding)
      throws GeneralSecurityException {
    final Cipher cipher = Cipher.getInstance(ALGORITHM);
    cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
    cipher.updateAAD(binding.getBytes(StandardCharsets.UTF_8));
    return cipher;
  }

  private static SecretKey key(final byte[] bytes) {
    if (bytes.length != KEY_BYTES) {
      throw new IllegalStateException(PlatformMessages.KEY_RING_ENTRY_INVALID);
    }
    return new SecretKeySpec(bytes, KEY_ALGORITHM);
  }

  private static byte[] decode(final String encoded) {
    try {
      return Base64.getDecoder().decode(encoded);
    } catch (IllegalArgumentException failure) {
      // The cause is dropped on purpose: its message quotes characters of the secret.
      throw new IllegalStateException(PlatformMessages.KEY_RING_ENTRY_INVALID);
    }
  }
}
