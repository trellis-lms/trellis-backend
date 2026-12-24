package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Implements the practice-answer port as an append-only native insert. */
@Repository
@RequiredArgsConstructor
class JpaPracticeAnswerRepository implements PracticeAnswerRepository {
  private final VideoPracticeAnswerJpaRepository answers;
  private final JsonMapper json;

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
            json.writeValueAsString(answer.answers()),
            answer.correctCount(),
            answer.totalCount(),
            answer.score(),
            answer.answeredAt(),
            answer.studyDate(),
            answer.outcome().name(),
            answer.selfRating() == null ? null : answer.selfRating().name(),
            answer.context().name(),
            answer.sentenceKey(),
            answer.clientAnswerId());
    if (id == null) {
      return Optional.empty();
    }
    return Optional.of(
        new PracticeAnswer(
            id,
            answer.learnerId(),
            answer.videoId(),
            answer.transcriptId(),
            answer.language(),
            answer.kind(),
            answer.segmentStartMs(),
            answer.segmentEndMs(),
            answer.sentence(),
            answer.answers(),
            answer.correctCount(),
            answer.totalCount(),
            answer.score(),
            answer.answeredAt(),
            answer.studyDate(),
            answer.outcome(),
            answer.selfRating(),
            answer.context(),
            answer.sentenceKey(),
            answer.clientAnswerId()));
  }

  @Override
  public List<PracticeOutcome> newestOutcomes(
      final long learnerId, final String videoId, final String sentenceKey, final int limit) {
    return answers.newestOfSentence(learnerId, videoId, sentenceKey, limit).stream()
        .map(VideoPracticeAnswerEntity::getOutcome)
        .toList();
  }
}
