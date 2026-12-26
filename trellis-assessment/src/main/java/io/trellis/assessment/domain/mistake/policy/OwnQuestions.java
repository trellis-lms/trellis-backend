package io.trellis.assessment.domain.mistake.policy;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.domain.mistake.model.MistakeSnapshot;
import java.util.ArrayList;
import java.util.List;

/** Reads a question of an own set from the parts the browser saved it with. */
public final class OwnQuestions {
  private static final char FIRST_LETTER = 'A';

  private OwnQuestions() {}

  /** One option of the saved content. */
  public record Choice(String text, boolean correct) {}

  /**
   * @param answer the text of a fill-in question, or null
   */
  public record Parts(String prompt, List<Choice> choices, String answer) {}

  /**
   * The kind the browser stated, or else what the parts say. A true/false group is told apart from
   * a multiple choice only by the stated kind.
   */
  public static MistakeKind kindOf(final MistakeKind stated, final Parts parts) {
    if (stated != null) {
      return stated;
    }
    if (parts.choices().isEmpty()) {
      return parts.answer() == null ? MistakeKind.ESSAY : MistakeKind.FILL_BLANK;
    }
    final long correct = parts.choices().stream().filter(Choice::correct).count();
    return correct > 1 ? MistakeKind.MULTIPLE : MistakeKind.SINGLE;
  }

  public static MistakeSnapshot.Question snapshotOf(
      final Parts parts, final MistakeKind kind, final String explanation) {
    final List<MistakeSnapshot.Option> options = new ArrayList<>(parts.choices().size());
    for (final Choice choice : parts.choices()) {
      final String id = String.valueOf((char) (FIRST_LETTER + options.size()));
      options.add(new MistakeSnapshot.Option(id, choice.text(), choice.correct()));
    }
    final boolean typed = kind == MistakeKind.FILL_BLANK && parts.answer() != null;
    return new MistakeSnapshot.Question(
        parts.prompt(),
        List.copyOf(options),
        typed ? List.of(parts.answer()) : List.of(),
        explanation);
  }
}
