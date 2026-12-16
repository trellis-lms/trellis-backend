package io.trellis.assessment.domain.model;

import java.util.List;

/**
 * What a learner sees of an item besides its prompt. It never holds a correct answer: that is the
 * {@link AnswerKey}, kept apart so a read meant for a learner cannot carry it by accident.
 */
public sealed interface ItemContent {

  /** The options of a single or multiple choice item, in the order they are shown. */
  record Choice(List<ChoiceOption> options) implements ItemContent {
    public Choice {
      options = List.copyOf(options);
    }
  }

  /** A true or false item is its prompt alone. */
  record TrueFalse() implements ItemContent {}

  /** A short answer item is its prompt alone. */
  record ShortAnswer() implements ItemContent {}

  /** The text of a cloze item, with a {@code {{id}}} marker where each blank goes. */
  record Cloze(String text) implements ItemContent {}

  /** The two columns of a pair item. Which left entry goes with which right one is the key. */
  record Pair(List<PairEntry> left, List<PairEntry> right) implements ItemContent {
    public Pair {
      left = List.copyOf(left);
      right = List.copyOf(right);
    }
  }
}
