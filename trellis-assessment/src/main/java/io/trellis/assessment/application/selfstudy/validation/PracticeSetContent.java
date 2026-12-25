package io.trellis.assessment.application.selfstudy.validation;

import java.util.List;

/**
 * What a student saves. The browser parses the text; the server keeps the parsed contents only to
 * tell which questions changed.
 */
public record PracticeSetContent(
    String title, String subject, String text, List<String> questionContents) {
  public PracticeSetContent {
    title = title == null ? "" : title.strip();
    subject = subject == null ? "" : subject.strip();
    text = text == null ? "" : text;
    questionContents =
        questionContents == null
            ? List.of()
            : questionContents.stream().map(content -> content == null ? "" : content).toList();
  }
}
