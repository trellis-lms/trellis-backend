package io.trellis.assessment.domain.model;

import java.util.List;

/**
 * The correct answer of an item. Only the owner who authors the item reads it; a learner never does
 * before grading.
 */
public sealed interface AnswerKey {

  /** Ids of the correct options: exactly one for a single choice item, at least one otherwise. */
  record Choice(List<String> correctOptionIds) implements AnswerKey {
    public Choice {
      correctOptionIds = List.copyOf(correctOptionIds);
    }
  }

  record TrueFalse(boolean statementIsTrue) implements AnswerKey {}

  /** Compared with the learner's answer after {@code AnswerNormalizer.normalize}. */
  record ShortAnswer(List<String> acceptedAnswers) implements AnswerKey {
    public ShortAnswer {
      acceptedAnswers = List.copyOf(acceptedAnswers);
    }
  }

  record Cloze(List<ClozeBlank> blanks) implements AnswerKey {
    public Cloze {
      blanks = List.copyOf(blanks);
    }
  }

  record Pair(List<PairMatch> matches) implements AnswerKey {
    public Pair {
      matches = List.copyOf(matches);
    }
  }
}
