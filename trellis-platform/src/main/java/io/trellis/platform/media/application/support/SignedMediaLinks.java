package io.trellis.platform.media.application.support;

import io.trellis.platform.media.api.MediaLinks;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SignedMediaLinks implements MediaLinks {
  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private final MediaProperties properties;

  @Override
  public Map<String, Link> linksTo(final Collection<String> refs) {
    return linksTo(refs, properties.urlTtl());
  }

  @Override
  public Map<String, Link> linksTo(final Collection<String> refs, final Duration ttl) {
    final List<Long> ids =
        refs.stream().map(MediaCallers::parseId).flatMap(Optional::stream).toList();
    if (ids.isEmpty()) {
      return Map.of();
    }
    return mediaStore.findAllById(ids).stream()
        .filter(media -> media.status() == MediaStatus.READY)
        .collect(Collectors.toMap(media -> media.id().toString(), media -> linkTo(media, ttl)));
  }

  private Link linkTo(final StoredMedia media, final Duration ttl) {
    final ObjectStorage.PresignedRequest signed = objectStorage.presignGet(media.objectKey(), ttl);
    return new Link(signed.url().toString(), signed.expiresAt(), media.width(), media.height());
  }
}
