package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.TranscriptReadingRepository;
import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Implements the readings port with native, version-guarded statements. */
@Repository
@RequiredArgsConstructor
class JpaTranscriptReadingRepository implements TranscriptReadingRepository {
  private static final TypeReference<List<ReadingLine>> LINE_LIST = new TypeReference<>() {};

  private final VideoTranscriptReadingJpaRepository readings;
  private final JsonMapper json;

  @Override
  public Optional<TranscriptReading> find(final long transcriptId) {
    return readings.findByTranscript(transcriptId).map(this::toDomain);
  }

  @Override
  public Optional<TranscriptReading> createIfAbsent(final TranscriptReading reading) {
    return readings
        .insertIfAbsent(
            reading.transcriptId(),
            reading.status().name(),
            reading.requestedEngineVersion(),
            reading.requestedAt(),
            reading.version())
        .map(
            id ->
                new TranscriptReading(
                    id,
                    reading.transcriptId(),
                    reading.status(),
                    reading.failureCode(),
                    reading.engineVersion(),
                    reading.requestedEngineVersion(),
                    reading.lines(),
                    reading.requestedAt(),
                    reading.completedAt(),
                    reading.version()));
  }

  @Override
  public boolean updateIfVersionMatches(final TranscriptReading next) {
    return readings.updateIfVersionMatches(
            next.id(),
            next.status().name(),
            next.failureCode() == null ? null : next.failureCode().name(),
            next.engineVersion(),
            next.requestedEngineVersion(),
            next.status() == TranscriptStatus.READY ? json.writeValueAsString(next.lines()) : null,
            next.requestedAt(),
            next.completedAt(),
            next.version(),
            next.version() - 1)
        > 0;
  }

  private TranscriptReading toDomain(final VideoTranscriptReadingEntity row) {
    final String lines =
        readings
            .findLines(row.getId())
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.READING_VANISHED_AFTER_CONFLICT));
    return new TranscriptReading(
        row.getId(),
        row.getTranscriptId(),
        row.getStatus(),
        row.getFailureCode(),
        row.getEngineVersion(),
        row.getRequestedEngineVersion(),
        json.readValue(lines, LINE_LIST),
        row.getRequestedAt(),
        row.getCompletedAt(),
        row.getVersion());
  }
}
