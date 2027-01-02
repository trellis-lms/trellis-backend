package io.trellis.assessment.application.reviewgame.support;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The questions of a deck whose key is open to the student, as they were asked, in the order of the
 * paper. Every way of playing reads them here, so none shows or marks more than the deck does.
 */
@Component
@RequiredArgsConstructor
public class ReviewGamePapers {
  private final ReviewGameQueries queries;
  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final AttemptPapers papers;

  public List<Question> open(
      final MistakeQueries.Scope scope, final ReviewGameQueries.DeckRow deck) {
    final Map<Long, ReviewGameQueries.PlayableRow> playable =
        queries.playable(scope, deck.attemptId()).stream()
            .collect(
                Collectors.toMap(
                    ReviewGameQueries.PlayableRow::questionRevisionId, Function.identity()));
    final ExamAttempt attempt =
        attemptRepository
            .ofTaker(Taker.student(scope.learnerId()), List.of(deck.roundId()))
            .stream()
            .filter(taken -> taken.id().equals(deck.attemptId()))
            .findFirst()
            .orElseThrow();
    final ExamRound round = roundRepository.findById(deck.roundId()).orElseThrow();

    final List<AttemptPapers.Question> paper =
        papers.read(round.questionSetId(), attempt.revision()).questions();
    final List<Question> questions = new ArrayList<>(playable.size());
    for (int index = 0; index < paper.size(); index++) {
      final AttemptPapers.Question question = paper.get(index);
      final ReviewGameQueries.PlayableRow row = playable.get(question.questionRevisionId());
      if (row == null || question.body() == null) {
        continue;
      }
      questions.add(
          new Question(
              row.questionRevisionId(),
              index + 1,
              row.kind(),
              row.correct(),
              question.body(),
              row.explanationsFrom()));
    }
    return questions;
  }

  public record Question(
      Long revisionId,
      int number,
      MistakeKind kind,
      boolean correct,
      QuestionBody body,
      Instant explanationsFrom) {}
}
