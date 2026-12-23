package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.question.port.AnswerKeyCipher;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-GCM with a configured key ring: the active key seals, any listed key opens, so a key is
 * rotated by adding the new one, making it active and keeping the old one for rows it sealed.
 */
public final class AesGcmAnswerKeyCipher implements AnswerKeyCipher {
  private static final String ALGORITHM = "AES/GCM/NoPadding";
  private static final String KEY_ALGORITHM = "AES";
  private static final String KEY_SEPARATOR = ":";
  private static final String BINDING = "%s/%s/%s";
  private static final int KEY_BYTES = 32;
  private static final int NONCE_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final int MAX_KEY_ID_LENGTH = 40;

  private final SecureRandom random = new SecureRandom();
  private final Map<String, SecretKey> keys;
  private final String activeKeyId;

  /** Each entry of {@code keys} is {@code <key id>:<Base64 of 32 random bytes>}. */
  public AesGcmAnswerKeyCipher(final String activeKeyId, final List<String> keys) {
    this.keys = parse(keys);
    this.activeKeyId = activeKeyId;
    if (!this.keys.containsKey(activeKeyId)) {
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_ACTIVE_MISSING);
    }
  }

  @Override
  public Sealed seal(final Long questionId, final int number, final String answerKey) {
    final byte[] nonce = new byte[NONCE_BYTES];
    random.nextBytes(nonce);

    try {
      final Cipher cipher =
          cipher(
              Cipher.ENCRYPT_MODE, keys.get(activeKeyId), nonce, activeKeyId, questionId, number);
      final byte[] ciphertext = cipher.doFinal(answerKey.getBytes(StandardCharsets.UTF_8));
      return new Sealed(activeKeyId, nonce, ciphertext);
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_UNSEALABLE, failure);
    }
  }

  @Override
  public String open(final Long questionId, final int number, final Sealed sealed) {
    final SecretKey key = keys.get(sealed.keyId());
    if (key == null) {
      throw new IllegalStateException(
          AssessmentMessages.ANSWER_KEY_UNKNOWN.formatted(sealed.keyId()));
    }

    try {
      final Cipher cipher =
          cipher(Cipher.DECRYPT_MODE, key, sealed.nonce(), sealed.keyId(), questionId, number);
      return new String(cipher.doFinal(sealed.ciphertext()), StandardCharsets.UTF_8);
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_UNREADABLE, failure);
    }
  }

  private static Cipher cipher(
      final int mode,
      final SecretKey key,
      final byte[] nonce,
      final String keyId,
      final Long questionId,
      final int number)
      throws GeneralSecurityException {
    final Cipher cipher = Cipher.getInstance(ALGORITHM);
    cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
    cipher.updateAAD(BINDING.formatted(keyId, questionId, number).getBytes(StandardCharsets.UTF_8));
    return cipher;
  }

  private static Map<String, SecretKey> parse(final List<String> entries) {
    final Map<String, SecretKey> parsed = new HashMap<>();
    for (final String entry : entries) {
      final String[] parts = entry.strip().split(KEY_SEPARATOR, -1);
      if (parts.length != 2 || parts[0].isEmpty() || parts[0].length() > MAX_KEY_ID_LENGTH) {
        throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_ENTRY_INVALID);
      }

      final byte[] bytes = decode(parts[1]);
      if (parsed.put(parts[0], new SecretKeySpec(bytes, KEY_ALGORITHM)) != null) {
        throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_ENTRY_INVALID);
      }
    }
    return Map.copyOf(parsed);
  }

  private static byte[] decode(final String encoded) {
    final byte[] bytes;
    try {
      bytes = Base64.getDecoder().decode(encoded);
    } catch (IllegalArgumentException failure) {
      // The cause is dropped on purpose: its message quotes characters of the secret.
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_ENTRY_INVALID);
    }

    if (bytes.length != KEY_BYTES) {
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_ENTRY_INVALID);
    }
    return bytes;
  }
}
