package io.trellis.identity.infrastructure.messaging;

import io.trellis.identity.IdentityMailProperties;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.view.IdentityMail;
import io.trellis.platform.security.crypto.AesGcmKeyRing;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public final class IdentityMailCipher {
  private static final int KEY_BYTES = 32;
  private static final int NONCE_BYTES = 12;
  private final IdentityMailProperties properties;
  private final AesGcmKeyRing ring;
  private final JsonMapper json;

  public IdentityMailCipher(
      IdentityMailProperties properties, SecureRandom random, JsonMapper json) {
    this.properties = properties;
    this.json = json;
    byte[] bytes = Base64.getDecoder().decode(properties.encryptionKey());
    if (bytes.length != KEY_BYTES)
      throw new IllegalArgumentException(IdentityMessages.MAIL_KEY_WRONG_SIZE);
    this.ring = AesGcmKeyRing.single(properties.keyVersion(), bytes, random);
  }

  public String encrypt(IdentityMail mail) {
    try {
      // Queued mail binds to the key version alone; changing that would strand what is queued.
      final AesGcmKeyRing.Sealed sealed = ring.seal(json.writeValueAsBytes(mail), keyId -> keyId);
      return Base64.getEncoder().encodeToString(sealed.nonce())
          + "."
          + Base64.getEncoder().encodeToString(sealed.ciphertext());
    } catch (GeneralSecurityException error) {
      throw new IllegalStateException(IdentityMessages.MAIL_ENCRYPT_FAILED);
    }
  }

  public IdentityMail decrypt(String version, String payload) {
    if (!properties.keyVersion().equals(version))
      throw new IllegalStateException(IdentityMessages.MAIL_KEY_VERSION_UNKNOWN);
    String[] parts = payload.split("\\.", -1);
    if (parts.length != 2)
      throw new IllegalStateException(IdentityMessages.MAIL_CIPHERTEXT_INVALID);
    try {
      byte[] nonce = Base64.getDecoder().decode(parts[0]);
      if (nonce.length != NONCE_BYTES)
        throw new IllegalStateException(IdentityMessages.MAIL_NONCE_INVALID);
      final AesGcmKeyRing.Sealed sealed =
          new AesGcmKeyRing.Sealed(version, nonce, Base64.getDecoder().decode(parts[1]));
      return json.readValue(ring.open(sealed, version), IdentityMail.class);
    } catch (GeneralSecurityException error) {
      throw new IllegalStateException(IdentityMessages.MAIL_DECRYPT_FAILED);
    }
  }
}
