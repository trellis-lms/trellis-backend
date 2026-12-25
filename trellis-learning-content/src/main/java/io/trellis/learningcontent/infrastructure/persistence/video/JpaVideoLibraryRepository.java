package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.SavedPosition;
import io.trellis.learningcontent.application.video.port.VideoLibraryRepository;
import io.trellis.learningcontent.domain.video.value.ImportedLibraryVideo;
import io.trellis.learningcontent.domain.video.value.LibraryVideoDetails;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Implements {@link VideoLibraryRepository}: every change is one native statement. */
@Repository
@RequiredArgsConstructor
class JpaVideoLibraryRepository implements VideoLibraryRepository {
  private final VideoLibraryEntryJpaRepository entries;
  private final JsonMapper json;

  @Override
  public void open(final Long learnerId, final LibraryVideoDetails details, final Instant now) {
    entries.open(
        learnerId,
        details.videoId().value(),
        details.title(),
        details.channelName(),
        details.durationSeconds(),
        languageOf(details),
        details.transcriptId(),
        now);
  }

  @Override
  public Optional<SavedPosition> recordPosition(
      final Long learnerId,
      final YoutubeVideoId videoId,
      final long positionMs,
      final Instant now) {
    return entries
        .recordPosition(learnerId, videoId.value(), positionMs, now)
        .map(
            row ->
                new SavedPosition(
                    row.getPreviousPositionMs(), row.getPreviousSave(), row.getPositionMs()));
  }

  @Override
  public boolean remove(final Long learnerId, final YoutubeVideoId videoId) {
    return entries.deleteByLearnerAndVideo(learnerId, videoId.value()) > 0;
  }

  @Override
  public int importVideos(
      final Long learnerId, final List<ImportedLibraryVideo> videos, final Instant now) {
    if (videos.isEmpty()) {
      return 0;
    }
    final List<ImportedVideoRow> rows =
        videos.stream().map(JpaVideoLibraryRepository::toImportedRow).toList();
    return entries.importEntries(learnerId, json.writeValueAsString(rows), now);
  }

  private static ImportedVideoRow toImportedRow(final ImportedLibraryVideo video) {
    final LibraryVideoDetails details = video.details();
    return new ImportedVideoRow(
        details.videoId().value(),
        details.title(),
        details.channelName(),
        details.durationSeconds(),
        languageOf(details),
        video.lastOpenedAt().toString());
  }

  private static String languageOf(final LibraryVideoDetails details) {
    return details.language() == null ? null : details.language().value();
  }

  /**
   * The JSON the import statement reads. Field names are the column aliases of its {@code
   * jsonb_to_recordset}; the instant travels as ISO text, which Postgres reads as {@code
   * timestamptz}.
   */
  private record ImportedVideoRow(
      String videoId,
      String title,
      String channelName,
      Integer durationSeconds,
      String language,
      String lastOpenedAt) {}
}
