package io.trellis.learningcontent.application.video.support;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.video.port.TranscriptReadingRepository;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.answer.policy.AnswerAlignment;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Finds the sentence an exercise names: a line of a transcript by its exact times, or the sentence
 * of a review card. The browser says where the sentence is, never what it says.
 */
@Component
@RequiredArgsConstructor
public class PracticeSentences {
  private static final String FIELD_TRANSCRIPT_ID = "transcriptId";

  private final VideoTranscriptLoader transcriptLoader;
  private final VideoTranscriptRepository transcripts;
  private final TranscriptReadingRepository readings;
  private final ReviewCardLoader cardLoader;

  /** The line of a transcript of {@code videoId} that starts and ends at exactly these times. */
  public PracticeSentence ofLine(
      final String videoId, final String transcriptId, final long startMs, final long endMs) {
    final VideoTranscript transcript = transcriptLoader.load(transcriptId);
    final Violations violations = new Violations();
    violations.check(
        transcript.videoId().value().equals(videoId),
        FIELD_TRANSCRIPT_ID,
        VideoValidationCodes.MISMATCH,
        "transcriptId does not belong to the video");
    violations.throwIfAny();
    final List<TranscriptSegment> segments = transcript.segments();
    for (int index = 0; index < segments.size(); index++) {
      final TranscriptSegment segment = segments.get(index);
      if (segment.startMs() == startMs && segment.endMs() == endMs) {
        return new PracticeSentence(
            videoId,
            transcript.language().value(),
            transcript.id(),
            startMs,
            endMs,
            segment.text(),
            piecesOf(transcript.id(), index, segment.text()),
            null,
            true);
      }
    }
    throw VideoErrors.practiceSentenceUnknown("line of transcript " + transcriptId);
  }

  /** The sentence of one of the learner's sentence cards. */
  public PracticeSentence ofCard(final long learnerId, final String cardId) {
    final ReviewCard card = cardLoader.requireOwned(learnerId, cardId);
    final CardSentence sentence = card.sentence();
    if (sentence == null) {
      throw VideoErrors.practiceSentenceUnknown("review card " + cardId);
    }
    return new PracticeSentence(
        sentence.videoId().value(),
        card.language().value(),
        sentence.transcriptId(),
        sentence.startMs(),
        sentence.endMs(),
        card.surface(),
        AnswerAlignment.matchingPieces(card.surface(), sentence.readingPieces()),
        card.id(),
        true);
  }

  /** The readings of a line the server holds as text elsewhere (a lesson), when there are any. */
  public List<ReadingPiece> piecesOf(
      final Long transcriptId, final long startMs, final long endMs, final String text) {
    if (transcriptId == null) {
      return null;
    }
    // A lesson keeps its own copy of the captions, so a transcript removed since only loses
    // readings.
    final List<TranscriptSegment> segments =
        transcripts.findById(transcriptId).map(VideoTranscript::segments).orElse(List.of());
    for (int index = 0; index < segments.size(); index++) {
      final TranscriptSegment segment = segments.get(index);
      if (segment.startMs() == startMs && segment.endMs() == endMs) {
        return piecesOf(transcriptId, index, text);
      }
    }
    return null;
  }

  private List<ReadingPiece> piecesOf(final long transcriptId, final int index, final String text) {
    final List<ReadingLine> lines =
        readings.find(transcriptId).map(TranscriptReading::lines).orElse(List.of());
    if (index >= lines.size() || !lines.get(index).spells(text)) {
      return null;
    }
    return lines.get(index).pieces();
  }
}
