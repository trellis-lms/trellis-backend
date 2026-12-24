package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.TranscriptReadingView;
import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;

/** Maps transcript readings to their REST representation. */
public final class TranscriptReadingMapper {
  private TranscriptReadingMapper() {}

  public static TranscriptReadingView toTranscriptReadingView(final TranscriptReading reading) {
    return new TranscriptReadingView(
        String.valueOf(reading.transcriptId()),
        reading.status(),
        reading.failureCode(),
        reading.engineVersion(),
        reading.lines().stream()
            .map(
                line ->
                    new TranscriptReadingView.ReadingLineView(
                        line.pieces().stream()
                            .map(TranscriptReadingMapper::toReadingPieceView)
                            .toList()))
            .toList());
  }

  public static TranscriptReadingView.ReadingPieceView toReadingPieceView(
      final ReadingPiece piece) {
    return new TranscriptReadingView.ReadingPieceView(
        piece.text(), toReadings(piece.readings()), piece.uncertain());
  }

  private static TranscriptReadingView.ReadingsView toReadings(final Readings readings) {
    return readings == null
        ? null
        : new TranscriptReadingView.ReadingsView(
            readings.kana(), readings.pinyin(), readings.zhuyin());
  }
}
