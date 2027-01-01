package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import java.time.Instant;
import java.util.List;

public interface TranslationProviderKeyRepository {
  List<TranslationProviderKeyRecord> all();

  /** The id the next row will take: the ciphertext is bound to it before the row exists. */
  long nextId();

  /** Replaces the provider's key; the new id is the key's revision. */
  void replace(TranslationProviderKeyRecord key);

  /** Flags the key of that revision; a report about a replaced key changes nothing. */
  void markRejected(TranslationAiProvider provider, long revision, Instant at);

  void clearRejected(TranslationAiProvider provider, long revision);

  /** Notes the latest limit of the key of that revision. */
  void markLimited(
      TranslationAiProvider provider, long revision, TranslationProviderLimit limit, Instant at);

  void clearLimit(TranslationAiProvider provider, long revision);

  /** False when the provider had no key. */
  boolean remove(TranslationAiProvider provider);
}
