package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.application.video.view.TranscriptReadingView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The video a sentence card was taken from.
 *
 * @param readingPieces how the sentence is read, piece by piece as in the transcript's readings;
 *     joined, their texts are the sentence; empty while there are no readings
 */
public record CardSentenceView(
    @NotNull String videoId,
    String transcriptId,
    @NotNull long startMs,
    @NotNull long endMs,
    @NotNull String videoTitle,
    @NotNull boolean spokenInVideo,
    @NotNull List<TranscriptReadingView.ReadingPieceView> readingPieces) {}
