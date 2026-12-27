package io.trellis.assessment.application.mistake.mapper;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.application.mistake.view.MistakeOptionView;
import io.trellis.assessment.application.mistake.view.MistakeQuestionView;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** An exam question as it is asked again. */
public final class MistakeQuestionMapper {
  private static final String TRUE_OPTION = "true";
  private static final String FALSE_OPTION = "false";

  private MistakeQuestionMapper() {}

  /** A question with its key; only for one whose key is open to the student. */
  public static MistakeQuestionView toQuestionView(
      final MistakeKind kind, final QuestionBody body, final boolean explained) {
    final List<MistakeOptionView> options = new ArrayList<>();
    if (kind == MistakeKind.TRUE_FALSE) {
      final boolean truth = Boolean.TRUE.equals(body.answerKey().correct());
      options.add(new MistakeOptionView(TRUE_OPTION, "", truth));
      options.add(new MistakeOptionView(FALSE_OPTION, "", !truth));
    } else if (kind == MistakeKind.STATEMENTS) {
      final Map<String, Boolean> truths =
          body.answerKey().statementAnswers().stream()
              .collect(
                  Collectors.toMap(StatementAnswer::statementId, StatementAnswer::statementIsTrue));
      for (final ContentEntry statement : body.content().statements()) {
        options.add(
            new MistakeOptionView(
                statement.id(), statement.text(), truths.getOrDefault(statement.id(), false)));
      }
    } else if (kind == MistakeKind.SINGLE || kind == MistakeKind.MULTIPLE) {
      for (final ContentEntry option : body.content().options()) {
        options.add(
            new MistakeOptionView(
                option.id(),
                option.text(),
                body.answerKey().correctOptionIds().contains(option.id())));
      }
    }
    return new MistakeQuestionView(
        body.prompt(),
        options,
        kind == MistakeKind.FILL_BLANK ? body.answerKey().acceptedAnswers() : List.of(),
        explained ? body.explanation() : null);
  }
}
