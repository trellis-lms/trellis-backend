package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.domain.videolesson.value.CueFlag;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.web.rest.dto.recording.RecordReadingResultRequest.ReadingPieceRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LessonCueRequest(
    @NotNull Long startMs,
    @NotNull Long endMs,
    @NotNull String text,
    String translation,
    List<@NotNull @Valid ReadingPieceRequest> readingPieces,
    CueFlag flag) {
  LessonCue toCue() {
    return new LessonCue(
        startMs,
        endMs,
        text,
        translation,
        readingPieces == null
            ? List.of()
            : readingPieces.stream().map(ReadingPieceRequest::toPiece).toList(),
        flag);
  }
}
