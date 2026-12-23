package io.trellis.learningcontent.infrastructure.security;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.platform.security.crypto.AesGcmKeyRing;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/** Provider keys sealed by the shared key ring (ADR 0019). */
final class AesGcmProviderKeyCipher implements ProviderKeyCipher {
  private static final String BINDING = "%s/%s/%s";

  private final AesGcmKeyRing ring;

  AesGcmProviderKeyCipher(final AesGcmKeyRing ring) {
    this.ring = ring;
  }

  @Override
  public Sealed seal(final CaptionProvider provider, final long rowId, final String key) {
    try {
      final AesGcmKeyRing.Sealed sealed =
          ring.seal(
              key.getBytes(StandardCharsets.UTF_8),
              keyId -> BINDING.formatted(keyId, provider, rowId));
      return new Sealed(sealed.keyId(), sealed.nonce(), sealed.ciphertext());
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(LearningContentMessages.PROVIDER_KEY_UNSEALABLE, failure);
    }
  }

  @Override
  public String open(final CaptionProvider provider, final long rowId, final Sealed sealed) {
    try {
      final byte[] plaintext =
          ring.open(
              new AesGcmKeyRing.Sealed(sealed.keyId(), sealed.nonce(), sealed.ciphertext()),
              BINDING.formatted(sealed.keyId(), provider, rowId));
      return new String(plaintext, StandardCharsets.UTF_8);
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(LearningContentMessages.PROVIDER_KEY_UNREADABLE, failure);
    }
  }
}
