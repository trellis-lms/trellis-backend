package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.view.AttemptQuestionView;
import io.trellis.assessment.application.attempt.view.AttemptSectionView;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.application.attempt.view.SavedAnswerView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionContent;
import io.trellis.assessment.domain.round.model.ExamRound;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Lays a paper out in the order of its attempt. Only the prompt, the content and the points of a
 * question are copied, which is what keeps the key and the explanation out.
 */
@Service
@RequiredArgsConstructor
public class AttemptViews {
  private final AttemptRepository attemptRepository;
  private final AttemptPapers papers;
  private final RoundClock clock;

  public AttemptView viewOf(final ExamAttempt attempt, final ExamRound round) {
    final AttemptPapers.Paper paper = papers.read(round.questionSetId(), attempt.revision());
    return new AttemptView(
        attempt.id().toString(),
        attempt.roundId().toString(),
        attempt.number(),
        attempt.state(),
        attempt.startedAt(),
        attempt.deadlineAt(),
        clock.now(),
        attempt.handedInAt(),
        attempt.handInKind(),
        attempt.leaveCount(),
        round.settings().leaveLimit(),
        round.settings().requireFullScreen(),
        sectionsOf(attempt, paper),
        attemptRepository.answersOf(attempt.id()).stream()
            .map(
                answer ->
                    new SavedAnswerView(
                        answer.questionRevisionId().toString(),
                        answer.response(),
                        answer.version(),
                        answer.savedAt()))
            .toList());
  }

  /** The sections with their questions and options in the order this attempt shows them. */
  public List<AttemptSectionView> sectionsOf(
      final ExamAttempt attempt, final AttemptPapers.Paper paper) {
    final List<AttemptSectionView> sections = new ArrayList<>();
    for (int i = 0; i < paper.sectionTitles().size(); i++) {
      sections.add(
          new AttemptSectionView(paper.sectionTitles().get(i), questionsOf(attempt, paper, i + 1)));
    }
    return sections;
  }

  private static List<AttemptQuestionView> questionsOf(
      final ExamAttempt attempt, final AttemptPapers.Paper paper, final int section) {
    final List<AttemptQuestionView> questions =
        paper.questions().stream()
            .filter(question -> question.sectionPosition() == section)
            .map(
                question -> {
                  final String id = question.questionRevisionId().toString();
                  return new AttemptQuestionView(
                      id,
                      question.body().type(),
                      question.body().prompt(),
                      ordered(question.body().content(), attempt, id),
                      question.points());
                })
            .toList();
    return inOrder(attempt.order().questions(), questions, AttemptQuestionView::questionRevisionId);
  }

  private static QuestionContent ordered(
      final QuestionContent content, final ExamAttempt attempt, final String questionRevisionId) {
    final List<String> order =
        attempt.order().options() == null
            ? null
            : attempt.order().options().get(questionRevisionId);
    return new QuestionContent(
        inOrder(order, content.options(), ContentEntry::id),
        content.statements(),
        content.leftEntries(),
        content.rightEntries(),
        content.items());
  }

  /** The items in the stored order; without one, or where it names no item, the paper's order. */
  private static <T> List<T> inOrder(
      final List<String> order, final List<T> items, final Function<T, String> id) {
    if (order == null) {
      return items;
    }
    return items.stream()
        .sorted(Comparator.comparingInt(item -> order.indexOf(id.apply(item))))
        .toList();
  }
}
