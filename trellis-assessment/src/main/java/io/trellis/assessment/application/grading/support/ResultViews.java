package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.dto.ResultStatus;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.support.AttemptViews;
import io.trellis.assessment.application.attempt.view.AttemptQuestionView;
import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.grading.view.AttemptResultView;
import io.trellis.assessment.application.grading.view.ResultQuestionView;
import io.trellis.assessment.application.grading.view.ResultSectionView;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.ResultChannel;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.round.model.ExamRound;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Lays out a handed-in paper with only the parts that are open to its student. */
@Service
@RequiredArgsConstructor
public class ResultViews {
  private static final AnswerResponse UNANSWERED =
      new AnswerResponse(null, null, null, null, null, null);

  private final ReleasedPapers releasedPapers;
  private final GradeRepository gradeRepository;
  private final AttemptRepository attemptRepository;
  private final AttemptPapers papers;
  private final AttemptViews attemptViews;
  private final RoundQueries roundQueries;
  private final RoundClock clock;

  public AttemptResultView viewOf(
      final ExamAttempt attempt, final ExamRound round, final boolean barred) {
    final ReleasedPapers.Asked asked =
        new ReleasedPapers.Asked(attempt.id(), round, seatOf(attempt, round, barred));
    final ReleasedPapers.Released released = releasedPapers.of(List.of(asked)).get(attempt.id());
    final ReleasedPapers.Released readable =
        released != null ? released : releasedPapers.whileMarking(asked).orElse(null);
    final Map<Long, AnswerResponse> answers =
        attemptRepository.answersForMarking(List.of(attempt.id())).stream()
            .filter(answer -> answer.response() != null)
            .collect(Collectors.toMap(MarkingAnswer::questionRevisionId, MarkingAnswer::response));
    return new AttemptResultView(
        attempt.id().toString(),
        round.id().toString(),
        round.settings().name(),
        roundQueries.examsOf(List.of(round.id())).get(round.id()).title(),
        attempt.number(),
        attempt.handedInAt(),
        attempt.handInKind(),
        round.settings().late(attempt.handedInAt()),
        (int) answers.values().stream().filter(AnswerResponse::answered).count(),
        released == null ? ResultStatus.WAITING : ResultStatus.RELEASED,
        released == null ? null : released.score(),
        released == null ? null : released.maxScore(),
        readable == null ? null : sectionsOf(attempt, round, readable, answers));
  }

  private ResultDisclosure.Seat seatOf(
      final ExamAttempt attempt, final ExamRound round, final boolean barred) {
    return ResultDisclosure.Seat.of(
        round.settings(),
        attempt.taker(),
        attemptRepository.ofTaker(attempt.taker(), List.of(round.id())),
        barred,
        clock.now());
  }

  private List<ResultSectionView> sectionsOf(
      final ExamAttempt attempt,
      final ExamRound round,
      final ReleasedPapers.Released released,
      final Map<Long, AnswerResponse> answers) {
    final AttemptPapers.Paper paper = papers.read(round.questionSetId(), attempt.revision());
    final Map<String, QuestionBody> bodies =
        paper.questions().stream()
            .collect(
                Collectors.toMap(
                    question -> question.questionRevisionId().toString(),
                    AttemptPapers.Question::body));
    final Map<Long, GradeItem> items =
        gradeRepository.itemsOf(released.grade().id()).stream()
            .collect(Collectors.toMap(GradeItem::questionRevisionId, Function.identity()));
    return attemptViews.sectionsOf(attempt, paper).stream()
        .map(
            section ->
                new ResultSectionView(
                    section.title(),
                    section.questions().stream()
                        .map(
                            question -> {
                              final Long id = Long.valueOf(question.questionRevisionId());
                              return questionOf(
                                  question,
                                  bodies.get(question.questionRevisionId()),
                                  items.get(id),
                                  answers.getOrDefault(id, UNANSWERED),
                                  released);
                            })
                        .toList()))
        .toList();
  }

  private static ResultQuestionView questionOf(
      final AttemptQuestionView question,
      final QuestionBody body,
      final GradeItem item,
      final AnswerResponse response,
      final ReleasedPapers.Released released) {
    final boolean hidden = released.hideIncorrectAnswers();
    final boolean keyMayShow = ResultDisclosure.keyMayShow(item, hidden);
    return new ResultQuestionView(
        question.questionRevisionId(),
        question.type(),
        question.prompt(),
        question.content(),
        question.points(),
        ResultDisclosure.markOf(item, released.open(), hidden),
        ResultDisclosure.pointsMayShow(item, released.open(), hidden) && item != null
            ? item.points()
            : null,
        released.open().contains(ResultChannel.SCORE) && item != null ? item.feedback() : null,
        released.open().contains(ResultChannel.RESPONSES) ? response : null,
        released.open().contains(ResultChannel.ANSWERS) && keyMayShow ? body.answerKey() : null,
        released.open().contains(ResultChannel.EXPLANATIONS) && keyMayShow
            ? body.explanation()
            : null);
  }
}
