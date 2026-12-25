package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.question.model.QuestionBody;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The text of a room's questions, read from the revision the room pinned. */
@Service
@RequiredArgsConstructor
public class LiveRoomQuestions {
  private final LiveChallengeRepository repository;
  private final AttemptPapers papers;

  public Map<Integer, QuestionBody> bodiesByPosition(final LiveChallenge room) {
    final Map<Long, QuestionBody> byRevision =
        papers.read(room.questionSetId(), room.revision()).questions().stream()
            .collect(
                Collectors.toMap(
                    AttemptPapers.Question::questionRevisionId,
                    AttemptPapers.Question::body,
                    (first, repeated) -> first));
    return repository.questionsOf(room.id()).stream()
        .collect(
            Collectors.toMap(
                LiveQuestionSlot::position, slot -> byRevision.get(slot.questionRevisionId())));
  }
}
