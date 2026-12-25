package io.trellis.assessment.domain.selfstudy.policy;

import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestions;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gives the questions of a saved set their ids. A question left as it was keeps its id wherever it
 * moved; a new or edited one takes a number never used in the set, so only its own progress starts
 * over.
 */
public final class QuestionIdentity {
  private static final int FIRST_NUMBER = 1;

  private QuestionIdentity() {}

  public static PracticeQuestions identify(
      final List<String> contents, final PracticeQuestions previous) {
    final Map<String, Deque<String>> free = new HashMap<>();
    for (final PracticeQuestion question : previous.items()) {
      free.computeIfAbsent(question.content(), content -> new ArrayDeque<>()).add(question.id());
    }

    int next = previous.nextNumber();
    final List<PracticeQuestion> identified = new ArrayList<>(contents.size());
    for (final String content : contents) {
      final Deque<String> kept = free.get(content);
      final String id =
          kept == null || kept.isEmpty() ? String.valueOf(next++) : kept.removeFirst();
      identified.add(new PracticeQuestion(id, content));
    }
    return new PracticeQuestions(identified, next);
  }

  public static PracticeQuestions identifyNew(final List<String> contents) {
    return identify(contents, new PracticeQuestions(List.of(), FIRST_NUMBER));
  }
}
