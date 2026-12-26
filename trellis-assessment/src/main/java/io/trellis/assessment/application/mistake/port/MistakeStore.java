package io.trellis.assessment.application.mistake.port;

import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.mistake.model.MistakeFact;
import io.trellis.assessment.domain.mistake.model.MistakePaper;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** The writes of the notebook. All run in the caller's transaction. */
public interface MistakeStore {
  /** Stores each answer once per item and event key; a second write replaces what it says. */
  void record(List<MistakeFact> facts);

  /** Writes from when each paper may be shown, replacing what was written before. */
  void savePapers(List<MistakePaper> papers);

  List<PaperRef> papersOfRound(Long roundId);

  /** Released papers of students the notebook holds nothing about yet, oldest first. */
  List<Long> unrecordedAttempts(int limit);

  /** Removes what came from an own set. */
  void forgetSet(Long setId);

  /** The answer already stored under this retry, whatever item it named. */
  Optional<StoredRetry> retryOf(Long learnerId, String eventKey);

  /** Stores one answer given from the notebook. */
  void recordRetry(
      Long learnerId,
      Long itemId,
      String eventKey,
      boolean correct,
      MistakeAnswer answer,
      Instant at);

  /** Holds the item until the transaction ends, so one item takes one answer at a time. */
  void lockItem(Long learnerId, Long itemId);

  record PaperRef(Long attemptId, Long learnerId) {}

  record StoredRetry(Long itemId, MistakeAnswer answer, boolean correct) {}
}
