package io.trellis.assessment.domain.question.model;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Everything one revision of a question says. Texts are stripped and blank optional texts become
 * null on construction, so an unchanged question compares equal to its stored revision.
 */
public record QuestionBody(
    QuestionType type,
    String prompt,
    QuestionContent content,
    AnswerKey answerKey,
    String explanation,
    String subject,
    String topic,
    QuestionDifficulty difficulty,
    String language) {
  public QuestionBody {
    prompt = prompt == null ? "" : prompt.strip();
    content = content == null ? new QuestionContent(null, null, null, null, null) : content;
    answerKey = answerKey == null ? new AnswerKey(null, null, null, null, null, null) : answerKey;
    explanation = blankToNull(explanation);
    subject = blankToNull(subject);
    topic = blankToNull(topic);
    language = blankToNull(language);
  }

  /**
   * The body as it is stored: what a learner may see carries no trace of the answer's order. Only
   * for a body that passed validation, because it renumbers the ids the key refers to.
   */
  public QuestionBody neutralized() {
    return switch (type) {
      case ORDERING -> {
        final NeutralOrder.Arranged items = NeutralOrder.arrange(content.items());
        yield rearranged(
            new QuestionContent(null, null, null, null, items.entries()),
            new AnswerKey(
                null,
                null,
                null,
                null,
                null,
                answerKey.order().stream().map(items.ids()::get).toList()));
      }
      case PAIR -> {
        final NeutralOrder.Arranged right = NeutralOrder.arrange(content.rightEntries());
        final Map<String, String> matches =
            answerKey.pairs().stream()
                .collect(Collectors.toMap(PairMatch::leftId, PairMatch::rightId));
        yield rearranged(
            new QuestionContent(null, null, content.leftEntries(), right.entries(), null),
            new AnswerKey(
                null,
                null,
                null,
                null,
                content.leftEntries().stream()
                    .map(left -> new PairMatch(left.id(), right.ids().get(matches.get(left.id()))))
                    .toList(),
                null));
      }
      default -> this;
    };
  }

  private QuestionBody rearranged(final QuestionContent shown, final AnswerKey key) {
    return new QuestionBody(
        type, prompt, shown, key, explanation, subject, topic, difficulty, language);
  }

  private static String blankToNull(final String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }
}
