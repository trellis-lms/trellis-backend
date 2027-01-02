package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.model.PracticeBlank;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements the practice-answer port as an append-only native insert, blanks as their rows. */
@Repository
@RequiredArgsConstructor
class JpaPracticeAnswerRepository implements PracticeAnswerRepository {
  private final VideoPracticeAnswerJpaRepository answers;
  private final VideoPracticeBlankJpaRepository blanks;

  @Override
  public Optional<PracticeAnswer> append(final PracticeAnswer answer) {
    final Long id =
        answers.append(
            answer.learnerId(),
            answer.videoId().value(),
            answer.transcriptId(),
            answer.language().value(),
            answer.kind().name(),
            answer.segmentStartMs(),
            answer.segmentEndMs(),
            answer.sentence(),
            answer.correctCount(),
            answer.totalCount(),
            answer.score(),
            answer.answeredAt(),
            answer.studyDate(),
            answer.outcome().name(),
            answer.selfRating() == null ? null : answer.selfRating().name(),
            answer.context().name(),
            answer.sentenceKey(),
            answer.clientAnswerId(),
            answer.typedText(),
            answer.graderVersion(),
            answer.reviewCardId());
    if (id == null) {
      return Optional.empty();
    }
    blanks.saveAll(answer.blanks().stream().map(blank -> toEntity(id, blank)).toList());
    return Optional.of(answer.withId(id));
  }

  @Override
  public Optional<PracticeOutcome> newestOutcomeForCard(
      final long learnerId, final long cardId, final Instant since) {
    return answers.newestOutcomeForCard(learnerId, cardId, since).map(PracticeOutcome::valueOf);
  }

  private static VideoPracticeBlankEntity toEntity(final long answerId, final PracticeBlank blank) {
    final VideoPracticeBlankEntity entity = new VideoPracticeBlankEntity();
    entity.setAnswerId(answerId);
    entity.setPosition(blank.position());
    entity.setStartOffset(blank.start());
    entity.setEndOffset(blank.end());
    entity.setExpected(blank.expected());
    entity.setTyped(blank.typed());
    entity.setCorrect(blank.correct());
    return entity;
  }

  @Override
  public List<PracticeOutcome> newestOutcomes(
      final long learnerId, final String videoId, final String sentenceKey, final int limit) {
    return answers.newestOfSentence(learnerId, videoId, sentenceKey, limit).stream()
        .map(VideoPracticeAnswerEntity::getOutcome)
        .toList();
  }
}
