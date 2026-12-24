package io.trellis.platform.media.application.support;

import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaOwner;
import io.trellis.platform.media.api.MediaReferences;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.error.MediaErrors;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Checks the pictures a module's content names and records them, in the module's transaction. */
@Service
@RequiredArgsConstructor
public class MediaReferenceWriter implements MediaReferences {

  private final MediaStore mediaStore;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void replace(
      final Long userId,
      final MediaOwner owner,
      final Map<MediaField, ? extends Collection<String>> refsByField) {
    final Map<String, Long> idsByRef = new LinkedHashMap<>();
    for (final Collection<String> refs : refsByField.values()) {
      for (final String ref : refs) {
        idsByRef.put(
            ref, MediaCallers.parseId(ref).orElseThrow(() -> MediaErrors.refNotFound(ref)));
      }
    }
    final Set<Long> usable = mediaStore.lockReadyOwned(idsByRef.values(), userId);
    for (final Map.Entry<String, Long> ref : idsByRef.entrySet()) {
      if (!usable.contains(ref.getValue())) {
        throw MediaErrors.refNotFound(ref.getKey());
      }
    }

    final Map<MediaField, Set<Long>> idsByField = new EnumMap<>(MediaField.class);
    refsByField.forEach(
        (field, refs) -> {
          final Set<Long> ids = new LinkedHashSet<>();
          refs.forEach(ref -> ids.add(idsByRef.get(ref)));
          if (!ids.isEmpty()) {
            idsByField.put(field, ids);
          }
        });
    mediaStore.replaceReferences(owner, idsByField);
  }
}
