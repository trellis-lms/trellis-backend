package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import java.time.Instant;
import java.util.List;

public interface ProviderKeyRepository {
  List<ProviderKeyRecord> all();

  /** The id the next row will take: the ciphertext is bound to it before the row exists. */
  long nextId();

  /** Replaces the provider's key; the new id is the key's revision. */
  void replace(ProviderKeyRecord key);

  /** Flags the key of that revision; a report about a replaced key changes nothing. */
  void markRejected(CaptionProvider provider, long revision, Instant at);

  /** False when the provider had no key. */
  boolean remove(CaptionProvider provider);
}
