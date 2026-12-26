package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestions;
import java.util.ArrayList;
import java.util.List;

/**
 * What a student saves. The browser parses the text; the server keeps the parsed contents only to
 * tell which questions changed.
 */
public record PracticeSetContent(
    String title, String subject, String text, List<Question> questions) {

  /** One question as saved; {@code kind} and {@code explanation} may be null. */
  public record Question(String content, MistakeKind kind, String explanation) {
    public Question {
      content = content == null ? "" : content;
      explanation = explanation == null || explanation.isBlank() ? null : explanation.strip();
    }
  }

  public PracticeSetContent {
    title = title == null ? "" : title.strip();
    subject = subject == null ? "" : subject.strip();
    text = text == null ? "" : text;
    questions = questions == null ? List.of() : List.copyOf(questions);
  }

  public List<String> questionContents() {
    return questions.stream().map(Question::content).toList();
  }

  /** The identified questions, which are in the order sent, with what each says about itself. */
  public PracticeQuestions described(final PracticeQuestions identified) {
    final List<PracticeQuestion> items = new ArrayList<>(identified.items().size());
    for (final PracticeQuestion question : identified.items()) {
      final Question sent = questions.get(items.size());
      items.add(question.described(sent.kind(), sent.explanation()));
    }
    return new PracticeQuestions(items, identified.nextNumber());
  }
}
