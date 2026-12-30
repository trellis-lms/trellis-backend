package io.trellis.learningcontent.application.video.port;

/**
 * Seals a caption or translation provider key bound to its row, so a value copied to another row
 * does not open.
 */
public interface ProviderKeyCipher {
  Sealed seal(Enum<?> provider, long rowId, String key);

  String open(Enum<?> provider, long rowId, Sealed sealed);

  record Sealed(String keyId, byte[] nonce, byte[] ciphertext) {}
}
