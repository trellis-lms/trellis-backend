package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundNotices;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.Share;
import io.trellis.assessment.domain.grading.policy.ObjectiveMarking;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.UserDisplayNames;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Gives handed-in papers their one automatic grade, and the automatic release where the round asks
 * for it. It runs in the transaction of the hand-in, under the attempt's row lock, so a paper is
 * never handed in without its grade.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttemptScoring {
  private static final int SCORE_DECIMALS = 2;

  private final AttemptPapers papers;
  private final AttemptRepository attemptRepository;
  private final GradeRepository gradeRepository;
  private final PaperReleasing releasing;
  private final RoundRepository roundRepository;
  private final UserDisplayNames displayNames;
  private final RoundNotices notices;
  private final RoundClock clock;

  /** A paper to mark, with the round it was written in. */
  public record Sheet(ExamRound round, ExamAttempt attempt) {}

  /** Marks papers being handed in now and tells the teacher about those waiting for them. */
  public void handedIn(final RequestContext ctx, final List<Sheet> sheets) {
    final List<Sheet> waiting =
        grade(sheets).stream()
            .filter(marked -> marked.grade().pendingCount() > 0)
            .map(Marked::sheet)
            .toList();
    tellTeachers(ctx, waiting);
  }

  /** Marks papers handed in before marking existed; nobody is told about old work. */
  public void older(final List<Sheet> sheets) {
    grade(sheets);
  }

  private List<Marked> grade(final List<Sheet> sheets) {
    if (sheets.isEmpty()) {
      return List.of();
    }
    final Map<Long, List<MarkingAnswer>> answers =
        attemptRepository
            .answersForMarking(sheets.stream().map(sheet -> sheet.attempt().id()).toList())
            .stream()
            .collect(Collectors.groupingBy(MarkingAnswer::attemptId));
    final Map<PinnedExam, AttemptPapers.Paper> exams = new HashMap<>();
    final Map<Long, Map<Taker, RoundParticipant>> rows = new HashMap<>();
    return sheets.stream()
        .map(
            sheet -> {
              final AttemptPapers.Paper paper =
                  exams.computeIfAbsent(
                      new PinnedExam(sheet.round().questionSetId(), sheet.attempt().revision()),
                      exam -> papers.read(exam.questionSetId(), exam.revision()));
              final ExamGrade grade =
                  store(sheet, paper, answers.getOrDefault(sheet.attempt().id(), List.of()));
              if (!voided(sheet, rows)) {
                releaseAtHandIn(sheet, grade);
              }
              return new Marked(sheet, grade);
            })
        .toList();
  }

  private ExamGrade store(
      final Sheet sheet, final AttemptPapers.Paper paper, final List<MarkingAnswer> answers) {
    final Map<Long, MarkingAnswer> given =
        answers.stream()
            .collect(Collectors.toMap(MarkingAnswer::questionRevisionId, Function.identity()));
    final List<GradeItem> items =
        paper.questions().stream()
            .map(question -> mark(sheet, question, given.get(question.questionRevisionId())))
            .toList();
    final ExamGrade grade =
        new ExamGrade(
            null,
            sheet.attempt().id(),
            ExamGrade.FIRST_NUMBER,
            sum(items.stream().map(GradeItem::points).filter(Objects::nonNull).toList()),
            sum(items.stream().map(GradeItem::maxPoints).toList()),
            (int) items.stream().filter(GradeItem::pending).count(),
            null,
            null,
            clock.now());
    return gradeRepository.create(grade, items);
  }

  /**
   * The teacher's choice for every purpose: a fully marked paper opens as it is handed in. What is
   * then readable still follows the rules, mode included.
   */
  private void releaseAtHandIn(final Sheet sheet, final ExamGrade grade) {
    final RoundSettings settings = sheet.round().settings();
    if (!settings.releaseAtHandIn()
        || grade.pendingCount() > 0
        || !ResultDisclosure.opensSomething(settings.release())) {
      return;
    }
    releasing.release(sheet.round(), grade, new PaperStandings.Standing(grade, null, null), null);
  }

  /** A voided paper is still marked, but never opens and waits for nobody. */
  private boolean voided(final Sheet sheet, final Map<Long, Map<Taker, RoundParticipant>> rows) {
    final RoundParticipant row =
        rows.computeIfAbsent(sheet.round().id(), this::rowsOf).get(sheet.attempt().taker());
    return row != null && row.invalidatedAt() != null;
  }

  private Map<Taker, RoundParticipant> rowsOf(final Long roundId) {
    return roundRepository.participantsOf(roundId).stream()
        .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
  }

  private static GradeItem mark(
      final Sheet sheet, final AttemptPapers.Question question, final MarkingAnswer answer) {
    final boolean unreadable = answer != null && answer.response() == null;
    final AnswerResponse response = answer == null ? null : answer.response();
    final Optional<Share> share =
        unreadable
            ? Optional.empty()
            : ObjectiveMarking.mark(
                question.body(), response, sheet.round().settings().statementScoring());
    final boolean essay = question.body() != null && question.body().type() == QuestionType.ESSAY;
    if (share.isEmpty() && (unreadable || !essay)) {
      log.warn(
          "Question left to a person: attempt {}, question revision {}",
          sheet.attempt().id(),
          question.questionRevisionId());
    }
    return new GradeItem(
        question.questionRevisionId(),
        share.map(part -> part.pointsOf(question.points())).orElse(null),
        question.points(),
        null);
  }

  private void tellTeachers(final RequestContext ctx, final List<Sheet> waiting) {
    if (waiting.isEmpty()) {
      return;
    }
    // A guest's name stays out of the teacher's inbox, which outlives the guest's details.
    final Map<Long, String> names =
        displayNames.namesOf(
            waiting.stream()
                .map(sheet -> sheet.attempt().taker().studentId())
                .filter(Objects::nonNull)
                .toList());
    final Map<ExamRound, List<Sheet>> byRound =
        waiting.stream().collect(Collectors.groupingBy(Sheet::round));
    byRound.forEach(
        (round, ofRound) -> {
          final Map<Taker, RoundParticipant> rows = rowsOf(round.id());
          for (final Sheet sheet : ofRound) {
            final Taker taker = sheet.attempt().taker();
            final RoundParticipant row = rows.get(taker);
            if (row != null && row.invalidatedAt() != null) {
              continue;
            }
            final String alias = row == null || taker.isGuest() ? null : row.alias();
            final String name =
                alias != null || taker.isGuest() ? alias : names.get(taker.studentId());
            notices.handedIn(ctx, round, sheet.attempt(), name);
          }
        });
  }

  private static BigDecimal sum(final List<BigDecimal> values) {
    return values.stream()
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .setScale(SCORE_DECIMALS, RoundingMode.HALF_UP);
  }

  private record PinnedExam(Long questionSetId, int revision) {}

  private record Marked(Sheet sheet, ExamGrade grade) {}
}
