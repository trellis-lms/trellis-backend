package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import java.util.List;

/** Port to {@code video_practice_answer}. Runs inside the caller's transaction. */
public interface PracticeAnswerRepository {
  /** Appends the answer and returns it with its id. */
  PracticeAnswer append(PracticeAnswer answer);

  /** Outcomes of the learner's newest answers to one sentence of one video, newest first. */
  List<PracticeOutcome> newestOutcomes(
      long learnerId, String videoId, String sentenceKey, int limit);
}
