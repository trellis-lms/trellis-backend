package io.trellis.learningcontent.application.wordmeaning.port;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.List;

public interface LineReadingQueries {
  /** The stored reading of the transcript line with exactly this text, empty when there is none. */
  List<ReadingPiece> piecesOf(long transcriptId, String line);
}
