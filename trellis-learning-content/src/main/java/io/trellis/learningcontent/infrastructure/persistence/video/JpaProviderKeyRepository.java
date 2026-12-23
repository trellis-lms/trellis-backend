package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaProviderKeyRepository implements ProviderKeyRepository {
  private final CaptionProviderKeyJpaRepository keys;

  @Override
  public List<ProviderKeyRecord> all() {
    return keys.findEvery().stream().map(CaptionSourceEntityMapper::toProviderKeyRecord).toList();
  }

  @Override
  public long nextId() {
    return keys.nextId();
  }

  @Override
  public void replace(final ProviderKeyRecord key) {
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
  public void markRejected(final CaptionProvider provider, final long revision, final Instant at) {
    keys.markRejected(provider.name(), revision, at);
  }

  @Override
  public boolean remove(final CaptionProvider provider) {
    return keys.deleteByProvider(provider.name()) > 0;
  }
}
