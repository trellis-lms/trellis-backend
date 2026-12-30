package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaTranslationProviderKeyRepository implements TranslationProviderKeyRepository {
  private final TranslationProviderKeyJpaRepository keys;

  @Override
  public List<TranslationProviderKeyRecord> all() {
    return keys.findEvery().stream()
        .map(TranslationProviderEntityMapper::toTranslationProviderKeyRecord)
        .toList();
  }

  @Override
  public long nextId() {
    return keys.nextId();
  }

  @Override
  public void replace(final TranslationProviderKeyRecord key) {
    keys.deleteByProvider(key.provider().name());
    keys.add(
        key.id(),
        key.provider().name(),
        key.sealed().keyId(),
        key.sealed().nonce(),
        key.sealed().ciphertext(),
        key.lastFour(),
        key.savedBy(),
        key.savedAt());
  }

  @Override
  public void markRejected(
      final TranslationAiProvider provider, final long revision, final Instant at) {
    keys.markRejected(provider.name(), revision, at);
  }

  @Override
  public void clearRejected(final TranslationAiProvider provider, final long revision) {
    keys.clearRejected(provider.name(), revision);
  }

  @Override
  public void markLimited(
      final TranslationAiProvider provider,
      final long revision,
      final TranslationProviderLimit limit,
      final Instant at) {
    keys.markLimited(provider.name(), revision, limit.name(), at);
  }

  @Override
  public void clearLimit(final TranslationAiProvider provider, final long revision) {
    keys.clearLimit(provider.name(), revision);
  }

  @Override
  public boolean remove(final TranslationAiProvider provider) {
    return keys.deleteByProvider(provider.name()) > 0;
  }
}
