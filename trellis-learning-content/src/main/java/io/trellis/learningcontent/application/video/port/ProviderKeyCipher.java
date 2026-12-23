package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionProvider;

/** Seals a provider key bound to its row, so a value copied to another row does not open. */
public interface ProviderKeyCipher {
  Sealed seal(CaptionProvider provider, long rowId, String key);

  String open(CaptionProvider provider, long rowId, Sealed sealed);

  record Sealed(String keyId, byte[] nonce, byte[] ciphertext) {}
}
