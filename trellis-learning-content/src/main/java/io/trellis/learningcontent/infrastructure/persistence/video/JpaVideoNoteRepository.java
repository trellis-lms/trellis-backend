package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.VideoNoteRepository;
import io.trellis.learningcontent.domain.video.model.VideoNote;
import io.trellis.learningcontent.domain.video.value.ImportedVideoNote;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Implements {@link VideoNoteRepository}: version-guarded writes through the entity. */
@Repository
@RequiredArgsConstructor
class JpaVideoNoteRepository implements VideoNoteRepository {
  private final VideoNoteJpaRepository notes;
  private final JsonMapper json;

  @Override
  public VideoNote create(final VideoNote draft) {
    final VideoNoteEntity row = new VideoNoteEntity();
    row.setLearnerId(draft.learnerId());
    row.setYoutubeVideoId(draft.videoId().value());
    row.setAtMs(draft.atMs());
    row.setBody(draft.body());
    row.setCreatedAt(draft.createdAt());
    row.setUpdatedAt(draft.updatedAt());
    row.setVersion(draft.version());

    return toDomain(notes.saveAndFlush(row));
  }

  @Override
  public Optional<VideoNote> findOwned(final long id, final Long learnerId) {
    return notes.findOwned(id, learnerId).map(JpaVideoNoteRepository::toDomain);
  }

  @Override
  public void update(final VideoNote next) {
    final int rows =
        notes.updateIfVersionMatches(
            next.id(),
            next.learnerId(),
            next.atMs(),
            next.body(),
            next.updatedAt(),
            next.version(),
            next.version() - 1);
    JdbcSupport.requireUpdated(rows, VideoNote.AGGREGATE_TYPE, next.id());
  }

  @Override
  public boolean delete(final long id, final Long learnerId) {
    return notes.deleteOwned(id, learnerId) > 0;
  }

  @Override
  public int importNotes(
      final Long learnerId, final List<ImportedVideoNote> imported, final Instant now) {
    if (imported.isEmpty()) {
      return 0;
    }
    final List<ImportedNoteRow> rows =
        imported.stream().map(JpaVideoNoteRepository::toImportedRow).toList();
    return notes.importNotes(learnerId, json.writeValueAsString(rows), now);
  }

  private static VideoNote toDomain(final VideoNoteEntity row) {
    return new VideoNote(
        row.getId(),
        row.getLearnerId(),
        new YoutubeVideoId(row.getYoutubeVideoId()),
        row.getAtMs(),
        row.getBody(),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getVersion());
  }

  private static ImportedNoteRow toImportedRow(final ImportedVideoNote note) {
    return new ImportedNoteRow(
        note.videoId().value(), note.atMs(), note.body(), note.createdAt().toString());
  }

  /** The JSON the import statement reads; see {@code JpaVideoLibraryRepository}. */
  private record ImportedNoteRow(String videoId, long atMs, String body, String createdAt) {}
}
