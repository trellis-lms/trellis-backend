package io.trellis.app.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.application.usecase.PurgeUnusedMediaUseCase;
import io.trellis.platform.media.error.MediaErrors;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

/** A picture whose object storage will not delete must keep its row, or nothing would retry it. */
class MediaPurgeRetryTest {

  @Test
  void aPictureStorageCannotDeleteKeepsItsRowForTheNextRun() {
    // Given
    val store = mock(MediaStore.class);
    val storage = mock(ObjectStorage.class);
    val properties = mock(MediaProperties.class);
    val media =
        new StoredMedia(
            1L, 2L, "media/2/a", MediaStatus.READY, "image/png", 10, 1, 1, Instant.EPOCH);
    when(properties.pendingAfter()).thenReturn(Duration.ofHours(1));
    when(properties.unusedAfter()).thenReturn(Duration.ofHours(24));
    when(store.findPurgeable(any(), any(), anyInt())).thenReturn(List.of(media));
    when(store.lockIfUnreferenced(1L)).thenReturn(true);
    doThrow(MediaErrors.storageUnavailable(new IllegalStateException()))
        .when(storage)
        .delete("media/2/a");
    val purge = new PurgeUnusedMediaUseCase(store, storage, properties, Clock.systemUTC());

    // When
    val removed = purge.execute(RequestContext.system("media-purge-test", Clock.systemUTC()));

    // Then
    assertEquals(0, removed);
    verify(store, never()).deleteIfUnreferenced(1L);
  }
}
