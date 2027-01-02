package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Port to {@code video_practice_answer}. Runs inside the caller's transaction. */
public interface PracticeAnswerRepository {
  /** Empty when the learner already has an answer with this client id: nothing is added. */
  Optional<PracticeAnswer> append(PracticeAnswer answer);

  /** Outcomes of the learner's newest answers to one sentence of one video, newest first. */
  List<PracticeOutcome> newestOutcomes(
      long learnerId, String videoId, String sentenceKey, int limit);

  /** Outcome of the learner's newest exercise done for a review card at or after {@code since}. */
  Optional<PracticeOutcome> newestOutcomeForCard(long learnerId, long cardId, Instant since);
}
