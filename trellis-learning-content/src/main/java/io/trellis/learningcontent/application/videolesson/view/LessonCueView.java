package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.application.video.view.TranscriptReadingView.ReadingPieceView;
import io.trellis.learningcontent.domain.videolesson.value.CueFlag;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LessonCueView(
    @NotNull long startMs,
    @NotNull long endMs,
    @NotNull String text,
    String translation,
    @NotNull List<ReadingPieceView> readingPieces,
    CueFlag flag) {}
