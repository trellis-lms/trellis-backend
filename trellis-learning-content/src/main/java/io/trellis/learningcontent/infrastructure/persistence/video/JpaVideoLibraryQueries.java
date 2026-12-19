package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.port.VideoLibraryQueries;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements the library read port. The recent list is one keyset query, so a page costs one
 * statement however many videos the learner holds.
 */
@Repository
@RequiredArgsConstructor
class JpaVideoLibraryQueries implements VideoLibraryQueries {
  private static final String SELECT_OWN_ENTRIES =
      "SELECT e.* FROM video_library_entry e WHERE TRUE";
  private static final String OWNED_BY_LEARNER = "e.learner_id = :learnerId";
  private static final String LEARNER_PARAMETER = "learnerId";
  private static final String VIDEO_PARAMETER = "videoId";
  private static final String SELECT_OWN_NOTES = "SELECT n.* FROM video_note n WHERE TRUE";
  private static final String NOTE_OWNED_BY_LEARNER = "n.learner_id = :learnerId";
  private static final String NOTE_OF_VIDEO = "n.youtube_video_id = :videoId";

  // (learner_id, last_opened_at DESC, id DESC) is the index that serves this order.
  private static final KeysetQuery RECENT_FIRST =
      KeysetQuery.descending(
          SortKey.of("e.last_opened_at", KeyType.TIMESTAMP), SortKey.of("e.id", KeyType.LONG));

  // (learner_id, youtube_video_id, at_ms, id) is the index that serves this order.
  private static final KeysetQuery TIMELINE_ORDER =
      KeysetQuery.ascending(SortKey.of("n.at_ms", KeyType.LONG), SortKey.of("n.id", KeyType.LONG));

  @PersistenceContext private EntityManager entityManager;

  private final VideoLibraryEntryJpaRepository entries;
  private final CursorCodec cursors;

  @Override
  public Optional<LibraryVideoView> find(final Long learnerId, final YoutubeVideoId videoId) {
    return entries
        .findByLearnerAndVideo(learnerId, videoId.value())
        .map(VideoLibraryEntityMapper::toLibraryVideoView);
  }

  @Override
  public CursorPage<LibraryVideoView> pageRecent(
      final Long learnerId, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT_OWN_ENTRIES)
            .and(OWNED_BY_LEARNER)
            .bind(LEARNER_PARAMETER, learnerId)
            .seek(RECENT_FIRST, cursor, limit);

    final Query query =
        entityManager.createNativeQuery(select.sql(), VideoLibraryEntryEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<VideoLibraryEntryEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((VideoLibraryEntryEntity) row);
    }

    return RECENT_FIRST
        .page(rows, limit, row -> List.of(row.getLastOpenedAt(), row.getId()), cursors)
        .map(VideoLibraryEntityMapper::toLibraryVideoView);
  }

  @Override
  public CursorPage<VideoNoteView> pageNotes(
      final Long learnerId, final YoutubeVideoId videoId, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT_OWN_NOTES)
            .and(NOTE_OWNED_BY_LEARNER)
            .and(NOTE_OF_VIDEO)
            .bind(LEARNER_PARAMETER, learnerId)
            .bind(VIDEO_PARAMETER, videoId.value())
            .seek(TIMELINE_ORDER, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), VideoNoteEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<VideoNoteEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((VideoNoteEntity) row);
    }

    return TIMELINE_ORDER
        .page(rows, limit, row -> List.of(row.getAtMs(), row.getId()), cursors)
        .map(VideoLibraryEntityMapper::toVideoNoteView);
  }
}
