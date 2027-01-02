package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.api.dto.PracticeRunMode;
import io.trellis.assessment.application.selfstudy.port.MockQuestionReader;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import io.trellis.assessment.domain.selfstudy.model.PracticeRunAnswer;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.PracticeRunMarking;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Marks answers against the keys of a set as it is now. */
@Component
@RequiredArgsConstructor
public class PracticeRunGrading {
  private final MockQuestionReader reader;

  public Optional<MockQuestion> question(final PracticeSet set, final String questionId) {
    return set.questions().items().stream()
        .filter(question -> question.id().equals(questionId))
        .findFirst()
        .map(reader::read);
  }

  /**
   * An answer to a question the set no longer holds is left out. Statements the run left unanswered
   * follow the turns taken, so they take no part in a race's rows of right answers.
   */
  public List<PracticeRunAnswer> grade(
      final PracticeSet set, final PracticeRunMode mode, final List<PracticeReply> replies) {
    final Map<String, PracticeQuestion> questions =
        set.questions().items().stream()
            .collect(Collectors.toMap(PracticeQuestion::id, Function.identity()));
    final List<PracticeRunAnswer> taken =
        replies.stream()
            .filter(reply -> questions.containsKey(reply.questionId()))
            .flatMap(
                reply ->
                    PracticeRunMarking.grade(
                        mode, reader.read(questions.get(reply.questionId())), reply)
                        .stream())
            .toList();
    // A flashcard run is the learner's own verdict on what was shown.
    if (mode == PracticeRunMode.FLASHCARD) {
      return taken;
    }
    return Stream.concat(
            taken.stream(),
            taken.stream()
                .filter(answer -> answer.statementId() != null)
                .map(PracticeRunAnswer::questionId)
                .distinct()
                .flatMap(
                    id ->
                        PracticeRunMarking.unanswered(reader.read(questions.get(id)), taken)
                            .stream()))
        .toList();
  }
}
