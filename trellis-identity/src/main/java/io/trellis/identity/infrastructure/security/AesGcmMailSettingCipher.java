package io.trellis.identity.infrastructure.security;

import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.MailSettingCipher;
import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.SealedPassword;
import io.trellis.platform.security.crypto.AesGcmKeyRing;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The mail password sealed by the key ring that also seals provider keys (ADR 0019). */
@Component
class AesGcmMailSettingCipher implements MailSettingCipher {
  private static final String BINDING = "%s/mail-setting/%s/%d/%s/%s";

  private final AesGcmKeyRing ring;

  AesGcmMailSettingCipher(
      @Value("${trellis.video.caption-sources.active-key-id}") final String activeKeyId,
      @Value("${trellis.video.caption-sources.encryption-keys}") final List<String> keys) {
    this.ring = AesGcmKeyRing.parse(activeKeyId, keys);
  }

  @Override
  public SealedPassword seal(
      final String host,
      final int port,
      final MailSecurity security,
      final String username,
      final String password) {
    try {
      final AesGcmKeyRing.Sealed sealed =
          ring.seal(
              password.getBytes(StandardCharsets.UTF_8),
              keyId -> BINDING.formatted(keyId, host, port, security, username));
      return new SealedPassword(sealed.keyId(), sealed.nonce(), sealed.ciphertext());
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(IdentityMessages.MAIL_PASSWORD_UNSEALABLE, failure);
    }
  }

  @Override
  public String open(
      final String host,
      final int port,
      final MailSecurity security,
      final String username,
      final SealedPassword password) {
    try {
      final byte[] plaintext =
          ring.open(
              new AesGcmKeyRing.Sealed(password.keyId(), password.nonce(), password.ciphertext()),
              BINDING.formatted(password.keyId(), host, port, security, username));
      return new String(plaintext, StandardCharsets.UTF_8);
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(IdentityMessages.MAIL_PASSWORD_UNREADABLE, failure);
    }
  }
}
