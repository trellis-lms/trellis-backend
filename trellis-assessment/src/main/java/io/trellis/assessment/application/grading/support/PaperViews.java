package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.dto.LeaveKind;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.support.AttemptViews;
import io.trellis.assessment.application.attempt.view.AttemptQuestionView;
import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.grading.view.PaperLeaveView;
import io.trellis.assessment.application.grading.view.PaperQuestionView;
import io.trellis.assessment.application.grading.view.PaperRefView;
import io.trellis.assessment.application.grading.view.PaperSectionView;
import io.trellis.assessment.application.grading.view.PaperView;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundRoster;
import io.trellis.assessment.application.round.support.TakerNames;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.AddressMask;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Lays out a handed-in paper for the round's teacher. */
@Service
@RequiredArgsConstructor
public class PaperViews {
  private static final AnswerResponse UNANSWERED =
      new AnswerResponse(null, null, null, null, null, null);

  private final GradeRepository gradeRepository;
  private final PaperStandings standings;
  private final AttemptRepository attemptRepository;
  private final AttemptPapers papers;
  private final AttemptViews attemptViews;
  private final RoundRepository roundRepository;
  private final RoundQueries roundQueries;
  private final RoundRoster roster;
  private final TakerNames takerNames;
  private final RoundClock clock;

  public PaperView viewOf(final ExamRound round, final ExamAttempt attempt) {
    final Instant now = clock.now();
    final Map<Taker, RoundParticipant> rows =
        roundRepository.participantsOf(round.id()).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    final Map<Taker, List<ExamAttempt>> handedIn =
        attemptRepository.ofRound(round.id()).stream()
            .map(other -> other.asOf(now))
            .filter(other -> !other.running())
            .collect(Collectors.groupingBy(ExamAttempt::taker));
    final Map<Long, PaperStandings.Standing> standing =
        standings.of(
            handedIn.values().stream().flatMap(List::stream).map(ExamAttempt::id).toList());
    final Set<Taker> seats = new HashSet<>(roster.seatsOf(List.of(round)).get(round.id()));
    seats.add(attempt.taker());
    final Map<Taker, TakerNames.SeatName> names = takerNames.of(seats);
    final Neighbours neighbours = neighbours(attempt, seats, names, rows, handedIn, standing);
    final PaperStandings.Standing own = standing.get(attempt.id());
    final RoundParticipant row = rows.get(attempt.taker());
    final boolean voided = row != null && row.invalidatedAt() != null;
    final List<AttemptEvent> events = attemptRepository.eventsOf(attempt.id());
    final AttemptEvent from =
        events.stream()
            .filter(event -> event.client().address() != null)
            .reduce((earlier, later) -> later)
            .orElse(null);
    final TakerNames.SeatName name =
        names.getOrDefault(attempt.taker(), TakerNames.SeatName.UNKNOWN);
    return new PaperView(
        attempt.id().toString(),
        round.id().toString(),
        round.settings().name(),
        roundQueries.examsOf(List.of(round.id())).get(round.id()).title(),
        attempt.taker().studentIdText(),
        attempt.taker().guestIdText(),
        name.name(),
        name.guestEmail(),
        row == null ? RoundSeatEntry.AUDIENCE : row.entry(),
        row == null ? null : row.alias(),
        attempt.number(),
        attempt.startedAt(),
        attempt.handedInAt(),
        attempt.handInKind(),
        round.settings().late(attempt.handedInAt()),
        attempt.leaveCount(),
        leavesOf(events),
        from == null ? null : AddressMask.mask(from.client().address()),
        from == null ? null : from.client().userAgent(),
        own.number(),
        own.score(),
        own.maxScore(),
        own.grade() == null ? 0 : own.grade().pendingCount(),
        own.status(),
        own.releasedAt(),
        own.released() == null ? null : own.released().score(),
        row != null && row.restrictedAt() != null,
        row == null ? null : row.invalidatedAt(),
        sectionsOf(round, attempt, own.grade()),
        papersOf(handedIn.getOrDefault(attempt.taker(), List.of()), standing, voided),
        neighbours.previous(),
        neighbours.next());
  }

  /** The questions a person scores: essays, and whatever the automatic marking left open. */
  public Set<Long> manualQuestions(final ExamRound round, final ExamAttempt attempt) {
    final Set<Long> manual =
        papers.read(round.questionSetId(), attempt.revision()).questions().stream()
            .filter(
                question -> question.body() != null && question.body().type() == QuestionType.ESSAY)
            .map(AttemptPapers.Question::questionRevisionId)
            .collect(Collectors.toSet());
    final List<ExamGrade> grades = gradeRepository.gradesOf(attempt.id());
    if (!grades.isEmpty()) {
      gradeRepository.itemsOf(grades.getLast().id()).stream()
          .filter(GradeItem::pending)
          .forEach(item -> manual.add(item.questionRevisionId()));
    }
    return manual;
  }

  private static List<PaperLeaveView> leavesOf(final List<AttemptEvent> events) {
    return events.stream()
        .filter(event -> event.leftAt() != null)
        .map(
            event ->
                new PaperLeaveView(
                    event.kind() == AttemptEventKind.LEFT
                        ? LeaveKind.LEFT
                        : LeaveKind.FULL_SCREEN_LEFT,
                    event.leftAt(),
                    event.returnedAt()))
        .toList();
  }

  private List<PaperSectionView> sectionsOf(
      final ExamRound round, final ExamAttempt attempt, final ExamGrade grade) {
    final AttemptPapers.Paper paper = papers.read(round.questionSetId(), attempt.revision());
    final Map<String, QuestionBody> bodies =
        paper.questions().stream()
            .collect(
                Collectors.toMap(
                    question -> question.questionRevisionId().toString(),
                    AttemptPapers.Question::body));
    final Map<Long, GradeItem> items =
        grade == null
            ? Map.of()
            : gradeRepository.itemsOf(grade.id()).stream()
                .collect(Collectors.toMap(GradeItem::questionRevisionId, Function.identity()));
    final Map<Long, AnswerResponse> answers =
        attemptRepository.answersForMarking(List.of(attempt.id())).stream()
            .filter(answer -> answer.response() != null)
            .collect(Collectors.toMap(MarkingAnswer::questionRevisionId, MarkingAnswer::response));
    final Set<Long> manual = manualQuestions(round, attempt);
    return attemptViews.sectionsOf(attempt, paper).stream()
        .map(
            section ->
                new PaperSectionView(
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
                                  manual.contains(id));
                            })
                        .toList()))
        .toList();
  }

  private static PaperQuestionView questionOf(
      final AttemptQuestionView question,
      final QuestionBody body,
      final GradeItem item,
      final AnswerResponse response,
      final boolean manual) {
    return new PaperQuestionView(
        question.questionRevisionId(),
        question.type(),
        question.prompt(),
        question.content(),
        question.points(),
        item == null ? null : item.points(),
        item == null ? null : item.feedback(),
        manual,
        response,
        body.answerKey(),
        body.explanation());
  }

  private static List<PaperRefView> papersOf(
      final List<ExamAttempt> attempts,
      final Map<Long, PaperStandings.Standing> standing,
      final boolean voided) {
    final Long counted =
        voided
            ? null
            : PaperStanding.counted(candidates(attempts, standing))
                .map(PaperStanding.Candidate::attemptId)
                .orElse(null);
    return attempts.stream()
        .sorted(Comparator.comparingInt(ExamAttempt::number))
        .map(
            attempt -> {
              final PaperStandings.Standing paper = standing.get(attempt.id());
              return new PaperRefView(
                  attempt.id().toString(),
                  attempt.number(),
                  attempt.handedInAt(),
                  paper.number(),
                  paper.status(),
                  paper.score(),
                  paper.maxScore(),
                  Objects.equals(attempt.id(), counted));
            })
        .toList();
  }

  private static List<PaperStanding.Candidate> candidates(
      final List<ExamAttempt> attempts, final Map<Long, PaperStandings.Standing> standing) {
    return attempts.stream().map(attempt -> standing.get(attempt.id()).candidate(attempt)).toList();
  }

  /** The papers that open for the students before and after, in the order of the round's list. */
  private static Neighbours neighbours(
      final ExamAttempt attempt,
      final Set<Taker> seats,
      final Map<Taker, TakerNames.SeatName> names,
      final Map<Taker, RoundParticipant> rows,
      final Map<Taker, List<ExamAttempt>> handedIn,
      final Map<Long, PaperStandings.Standing> standing) {
    final List<Taker> ordered = new ArrayList<>();
    final Map<Taker, String> opens = new HashMap<>();
    for (final Taker taker : seats) {
      final RoundParticipant row = rows.get(taker);
      final boolean voided = row != null && row.invalidatedAt() != null;
      if (!voided) {
        PaperStanding.opened(candidates(handedIn.getOrDefault(taker, List.of()), standing))
            .ifPresent(paper -> opens.put(taker, paper.attemptId().toString()));
      }
      if (opens.containsKey(taker) || taker.equals(attempt.taker())) {
        ordered.add(taker);
      }
    }
    ordered.sort(
        Comparator.<Taker, String>comparing(
                taker -> names.getOrDefault(taker, TakerNames.SeatName.UNKNOWN).name(),
                String.CASE_INSENSITIVE_ORDER)
            .thenComparing(taker -> Long.toString(taker.seatKey())));
    final int at = ordered.indexOf(attempt.taker());
    return new Neighbours(
        at > 0 ? opens.get(ordered.get(at - 1)) : null,
        at < ordered.size() - 1 ? opens.get(ordered.get(at + 1)) : null);
  }

  private record Neighbours(String previous, String next) {}
}
