package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.application.selfstudy.port.MockQuestionReader;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The browser writes a question as {@code [prompt, [[choice, isCorrect]...], answer]}. Anything
 * else is shown as it stands and left to the learner to check.
 */
@Component
@RequiredArgsConstructor
class JsonMockQuestionReader implements MockQuestionReader {
  private static final int PARTS = 3;

  private final JsonMapper json;

  @Override
  public MockQuestion read(final PracticeQuestion question) {
    final JsonNode parts = tree(question.content());
    if (parts == null || !parts.isArray() || parts.size() < PARTS || !parts.get(0).isString()) {
      return new MockQuestion(
          question.id(),
          MistakeKind.ESSAY,
          question.content(),
          List.of(),
          null,
          question.explanation());
    }
    final List<MockQuestion.Choice> choices = new ArrayList<>();
    for (final JsonNode choice : parts.get(1)) {
      choices.add(
          new MockQuestion.Choice(
              String.valueOf(choices.size() + 1),
              choice.path(0).asString(""),
              choice.path(1).asBoolean(false)));
    }
    final String answer = parts.get(2).isString() ? parts.get(2).asString() : null;
    final MistakeKind kind = question.kind() == null ? inferred(choices, answer) : question.kind();
    final boolean typed = kind == MistakeKind.FILL_BLANK || kind == MistakeKind.ESSAY;
    return new MockQuestion(
        question.id(),
        kind,
        parts.get(0).asString(),
        typed ? List.of() : choices,
        answer,
        question.explanation());
  }

  private JsonNode tree(final String content) {
    try {
      return json.readTree(content);
    } catch (final JacksonException e) {
      return null;
    }
  }

  /** Sets saved without kinds: a statement set cannot be told from a multiple choice. */
  private static MistakeKind inferred(
      final List<MockQuestion.Choice> choices, final String answer) {
    if (choices.isEmpty()) {
      return answer == null ? MistakeKind.ESSAY : MistakeKind.FILL_BLANK;
    }
    return choices.stream().filter(MockQuestion.Choice::correct).count() == 1
        ? MistakeKind.SINGLE
        : MistakeKind.MULTIPLE;
  }
}
