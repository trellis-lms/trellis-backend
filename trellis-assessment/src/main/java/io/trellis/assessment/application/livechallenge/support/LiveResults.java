package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.api.live.LiveOptionCount;
import io.trellis.assessment.application.livechallenge.mapper.LiveChallengeMapper;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.view.LiveAnswerResultView;
import io.trellis.assessment.application.livechallenge.view.LivePlayerResultView;
import io.trellis.assessment.application.livechallenge.view.LiveQuestionResultView;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import io.trellis.assessment.domain.livechallenge.policy.LiveQuestions;
import io.trellis.assessment.domain.livechallenge.policy.LiveRanking;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.identity.api.UserDisplayNames;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** What a finished room shows: the questions that were played and who scored what. */
@Service
@RequiredArgsConstructor
public class LiveResults {
  private final LiveChallengeRepository repository;
  private final LiveRoomQuestions roomQuestions;
  private final UserDisplayNames names;

  /** The played questions, counting the answers of those not removed. */
  public List<LiveQuestionResultView> questionsOf(
      final LiveChallenge room, final List<LiveSubmission> answers) {
    final Map<Integer, QuestionBody> bodies = roomQuestions.bodiesByPosition(room);
    return repository.questionsOf(room.id()).stream()
        .filter(slot -> slot.closedAt() != null)
        .map(slot -> toResult(slot, bodies.get(slot.position()), answers))
        .toList();
  }

  /** Every player not removed, best first. */
  public List<LivePlayerResultView> playersOf(
      final LiveChallenge room,
      final List<LiveRanking.Place> places,
      final List<LiveSubmission> answers) {
    final Map<Long, String> displayNames =
        names.namesOf(places.stream().map(place -> place.participant().studentId()).toList());
    final Map<Long, List<LiveAnswerResultView>> byStudent =
        answers.stream()
            .collect(
                Collectors.groupingBy(
                    LiveSubmission::studentId,
                    Collectors.mapping(LiveResults::toAnswer, Collectors.toList())));

    return places.stream()
        .map(
            place -> {
              final LiveParticipant participant = place.participant();
              return new LivePlayerResultView(
                  participant.studentId().toString(),
                  displayNames.getOrDefault(participant.studentId(), ""),
                  participant.points(),
                  place.rank(),
                  participant.correctCount(),
                  byStudent.getOrDefault(participant.studentId(), List.of()));
            })
        .sorted(
            Comparator.comparing(LivePlayerResultView::rank)
                .thenComparing(LivePlayerResultView::name)
                .thenComparing(LivePlayerResultView::playerId))
        .toList();
  }

  public List<LiveSubmission> answersOfSeated(
      final LiveChallenge room, final List<LiveRanking.Place> places) {
    final Set<Long> seated =
        places.stream().map(place -> place.participant().studentId()).collect(Collectors.toSet());
    return repository.answersOf(room.id()).stream()
        .filter(answer -> seated.contains(answer.studentId()))
        .toList();
  }

  public static LiveAnswerResultView toAnswer(final LiveSubmission answer) {
    return new LiveAnswerResultView(
        answer.position(), answer.choices(), answer.correct(), answer.points());
  }

  private static LiveQuestionResultView toResult(
      final LiveQuestionSlot slot, final QuestionBody body, final List<LiveSubmission> answers) {
    final List<LiveSubmission> given =
        answers.stream().filter(answer -> answer.position() == slot.position()).toList();
    final Map<String, Long> counts =
        given.stream()
            .flatMap(answer -> answer.choices().stream())
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

    return new LiveQuestionResultView(
        slot.position(),
        body.type(),
        body.prompt(),
        LiveChallengeMapper.toOptions(body),
        slot.voided() ? List.of() : LiveQuestions.correctChoices(body),
        slot.voided() ? null : body.explanation(),
        slot.voided(),
        LiveQuestions.choiceIds(body).stream()
            .map(id -> new LiveOptionCount(id, counts.getOrDefault(id, 0L).intValue()))
            .toList(),
        given.size());
  }
}
