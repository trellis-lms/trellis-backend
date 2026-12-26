package io.trellis.assessment.infrastructure.persistence.mistake;

import io.trellis.assessment.application.mistake.port.MistakeStore;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.mistake.model.MistakeFact;
import io.trellis.assessment.domain.mistake.model.MistakePaper;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
class JpaMistakeStore implements MistakeStore {
  private final MistakeItemJpaRepository items;
  private final MistakeEventJpaRepository events;
  private final MistakePaperJpaRepository papers;
  private final JsonMapper json;

  @Override
  public void record(final List<MistakeFact> facts) {
    if (facts.isEmpty()) {
      return;
    }
    final String rows = json.writeValueAsString(facts);
    items.upsert(rows);
    items.keepMissedKinds(rows);
    events.upsert(rows);
  }

  @Override
  public void savePapers(final List<MistakePaper> saved) {
    if (!saved.isEmpty()) {
      papers.upsert(json.writeValueAsString(saved));
    }
  }

  @Override
  public List<PaperRef> papersOfRound(final Long roundId) {
    return papers.ofRound(roundId).stream()
        .map(row -> new PaperRef(row.getAttemptId(), row.getLearnerId()))
        .toList();
  }

  @Override
  public List<Long> unrecordedAttempts(final int limit) {
    return papers.unrecorded(limit);
  }

  @Override
  public void forgetSet(final Long setId) {
    events.deleteOfSet(setId);
    items.deleteOfSet(setId);
  }

  @Override
  public Optional<StoredRetry> retryOf(final Long learnerId, final String eventKey) {
    return events.retries(learnerId, eventKey).stream()
        .findFirst()
        .map(row -> new StoredRetry(row.getItemId(), answerOf(row.getAnswer()), row.getCorrect()));
  }

  @Override
  public void recordRetry(
      final Long learnerId,
      final Long itemId,
      final String eventKey,
      final boolean correct,
      final MistakeAnswer answer,
      final Instant at) {
    events.insertRetry(
        learnerId,
        itemId,
        eventKey,
        correct,
        answer == null ? null : json.writeValueAsString(answer),
        at);
  }

  @Override
  public void lockItem(final Long learnerId, final Long itemId) {
    items.lock(learnerId, itemId);
  }

  private MistakeAnswer answerOf(final String stored) {
    return stored == null ? null : json.readValue(stored, MistakeAnswer.class);
  }
}
