package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.question.port.AnswerKeyCipher;
import io.trellis.platform.security.crypto.AesGcmKeyRing;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.List;

/**
 * Answer keys sealed by the shared key ring, bound to their question and revision. A key is rotated
 * by adding the new one, making it active and keeping the old one for rows it sealed.
 */
public final class AesGcmAnswerKeyCipher implements AnswerKeyCipher {
  private static final String BINDING = "%s/%s/%s";

  private final AesGcmKeyRing ring;

  /** Each entry of {@code keys} is {@code <key id>:<Base64 of 32 random bytes>}. */
  public AesGcmAnswerKeyCipher(final String activeKeyId, final List<String> keys) {
    this.ring = AesGcmKeyRing.parse(activeKeyId, keys);
  }

  @Override
  public Sealed seal(final Long questionId, final int number, final String answerKey) {
    try {
      final AesGcmKeyRing.Sealed sealed =
          ring.seal(
              answerKey.getBytes(StandardCharsets.UTF_8),
              keyId -> BINDING.formatted(keyId, questionId, number));
      return new Sealed(sealed.keyId(), sealed.nonce(), sealed.ciphertext());
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_UNSEALABLE, failure);
    }
  }

  @Override
  public String open(final Long questionId, final int number, final Sealed sealed) {
    if (!ring.holds(sealed.keyId())) {
      throw new IllegalStateException(
          AssessmentMessages.ANSWER_KEY_UNKNOWN.formatted(sealed.keyId()));
    }

    try {
      final byte[] plaintext =
          ring.open(
              new AesGcmKeyRing.Sealed(sealed.keyId(), sealed.nonce(), sealed.ciphertext()),
              BINDING.formatted(sealed.keyId(), questionId, number));
      return new String(plaintext, StandardCharsets.UTF_8);
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(AssessmentMessages.ANSWER_KEY_UNREADABLE, failure);
    }
  }
}
