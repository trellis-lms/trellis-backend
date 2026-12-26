package io.trellis.assessment.application.mistake.support;

import io.trellis.assessment.domain.mistake.policy.OwnQuestions;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the browser's canonical form of a question, {@code [prompt, [[option, correct]], answer]}.
 * A content of any other shape is no question the notebook can ask.
 */
@Component
@RequiredArgsConstructor
class PracticeContents {
  private static final int PROMPT = 0;
  private static final int CHOICES = 1;
  private static final int ANSWER = 2;
  private static final int CHOICE_TEXT = 0;
  private static final int CHOICE_CORRECT = 1;

  private final JsonMapper json;

  Optional<OwnQuestions.Parts> partsOf(final String content) {
    final JsonNode parts;
    try {
      parts = json.readTree(content);
    } catch (JacksonException unreadable) {
      return Optional.empty();
    }
    if (!parts.isArray() || !parts.path(PROMPT).isString() || !parts.path(CHOICES).isArray()) {
      return Optional.empty();
    }
    final List<OwnQuestions.Choice> choices = new ArrayList<>();
    for (final JsonNode choice : parts.path(CHOICES)) {
      choices.add(
          new OwnQuestions.Choice(
              choice.path(CHOICE_TEXT).asString(""), choice.path(CHOICE_CORRECT).asBoolean(false)));
    }
    final JsonNode answer = parts.path(ANSWER);
    return Optional.of(
        new OwnQuestions.Parts(
            parts.path(PROMPT).asString(), choices, answer.isString() ? answer.asString() : null));
  }
}
