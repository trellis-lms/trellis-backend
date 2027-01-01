package io.trellis.assessment.domain.selfstudy.model;

import io.trellis.assessment.api.dto.MistakeKind;
import java.util.List;

/**
 * One question as it was when a mock exam started, with its key, so a later edit of the set changes
 * neither the marking nor the history.
 *
 * @param answer the accepted text of a fill-in-the-blank, or the model answer of an essay
 */
public record MockQuestion(
    String id,
    MistakeKind kind,
    String prompt,
    List<Choice> choices,
    String answer,
    String explanation) {

  public record Choice(String id, String text, boolean correct) {}

  public MockQuestion {
    choices = choices == null ? List.of() : List.copyOf(choices);
  }
}
