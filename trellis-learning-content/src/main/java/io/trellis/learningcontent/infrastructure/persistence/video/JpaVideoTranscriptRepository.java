package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import io.trellis.learningcontent.infrastructure.persistence.video.VideoTranscriptJpaRepository.Documents;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Implements the module's port over {@code video_transcript} and {@code video_source}. Creation is
 * a native {@code ON CONFLICT} statement because the unique key has to pick the winner of
 * concurrent first requests; every write is guarded by the version the caller read.
 */
@Repository
@RequiredArgsConstructor
class JpaVideoTranscriptRepository implements VideoTranscriptRepository {
  private static final TypeReference<List<TranscriptSegment>> SEGMENT_LIST =
      new TypeReference<>() {};

  private final VideoTranscriptJpaRepository transcripts;
  private final VideoSourceJpaRepository sources;
  private final JsonMapper json;

  @Override
  public Optional<String> titleOf(final YoutubeVideoId videoId) {
    return sources.findByYoutubeVideoId(videoId.value()).map(VideoSourceEntity::getTitle);
  }

  @Override
  public Optional<Instant> oldestPendingRequestedAfter(final Instant after) {
    return transcripts.oldestPendingRequestedAfter(after);
  }

  @Override
  public Optional<VideoTranscript> findById(final long id) {
    return transcripts.findById(id).map(this::toDomain);
  }

  @Override
  public Optional<VideoTranscript> findByRequest(
      final YoutubeVideoId videoId, final LanguageCode language, final LanguageCode translateTo) {
    return sources
        .findByYoutubeVideoId(videoId.value())
        .flatMap(
            source ->
                transcripts.findByRequest(
                    source.getId(),
                    language.value(),
                    translateTo == null ? null : translateTo.value()))
        .map(this::toDomain);
  }

  @Override
  public Optional<VideoTranscript> createIfAbsent(final VideoTranscript.Draft draft) {
    final long sourceId = sources.upsertAndGetId(draft.videoId().value(), draft.requestedAt());
    return transcripts
        .insertIfAbsent(
            sourceId,
            draft.language().value(),
            draft.translateTo() == null ? null : draft.translateTo().value(),
            draft.requestedAt())
        .flatMap(transcripts::findById)
        .map(this::toDomain);
  }

  @Override
  public boolean updateIfVersionMatches(final VideoTranscript next) {
    final int rows =
        transcripts.updateIfVersionMatches(
            next.id(),
            next.status().name(),
            next.failureCode() == null ? null : next.failureCode().name(),
            next.track() == null ? null : next.track().kind().name(),
            next.track() == null || next.track().kindKnown(),
            next.track() == null ? null : next.track().sourceLanguage(),
            json.writeValueAsString(next.segments()),
            json.writeValueAsString(next.translation()),
            next.requestedAt(),
            next.completedAt(),
            next.version(),
            next.attempt(),
            next.version() - 1,
            next.captionSource() == null ? null : next.captionSource().name(),
            next.availableLanguages().isEmpty()
                ? null
                : String.join(",", next.availableLanguages()),
            next.sourcesChangedAt(),
            next.fallbackTranscriptId());
    if (rows == 0) {
      return false;
    }
    if (next.video() != null) {
      final Instant now = next.completedAt() == null ? next.requestedAt() : next.completedAt();
      final VideoAvailability availability = next.video().availability();
      sources.updateMetadata(
          next.videoSourceId(),
          next.video().title(),
          next.video().channelName(),
          next.video().durationSeconds(),
          availability.privacy() == null ? null : availability.privacy().name(),
          availability.embeddable(),
          availability.ageRestricted(),
          now);
    }
    return true;
  }

  private VideoTranscript toDomain(final VideoTranscriptEntity transcript) {
    final VideoSourceEntity source =
        sources
            .findById(transcript.getVideoSourceId())
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.TRANSCRIPT_WITHOUT_VIDEO_SOURCE));
    final Documents documents =
        transcripts
            .findDocuments(transcript.getId())
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.TRANSCRIPT_VANISHED_MID_READ));
    return VideoTranscriptEntities.toDomain(
        transcript,
        source,
        json.readValue(documents.getSegments(), SEGMENT_LIST),
        json.readValue(documents.getTranslation(), SEGMENT_LIST));
  }
}
