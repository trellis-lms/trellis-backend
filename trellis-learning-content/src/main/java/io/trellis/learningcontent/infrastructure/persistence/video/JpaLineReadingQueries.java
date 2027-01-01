package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.wordmeaning.port.LineReadingQueries;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
class JpaLineReadingQueries implements LineReadingQueries {
  private static final TypeReference<List<ReadingPiece>> PIECES = new TypeReference<>() {};

  private final VideoTranscriptReadingJpaRepository readings;
  private final JsonMapper json;

  @Override
  public List<ReadingPiece> piecesOf(final long transcriptId, final String line) {
    return readings
        .findPieces(transcriptId, line)
        .map(pieces -> json.readValue(pieces, PIECES))
        .orElse(List.of());
  }
}
