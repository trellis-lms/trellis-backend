package io.trellis.learningcontent.domain.wordmeaning.policy;

import io.trellis.learningcontent.domain.wordmeaning.model.DictionaryEntry;
import io.trellis.learningcontent.domain.wordmeaning.model.Sense;
import java.util.ArrayList;
import java.util.List;

/** Which meanings the model is offered: every entry gets a say before any entry gets a second. */
public final class Senses {
  private static final int MAX_SENSES = 20;

  private Senses() {}

  public static List<Sense> of(final List<DictionaryEntry> entries) {
    final List<Sense> senses = new ArrayList<>();
    for (int round = 0; senses.size() < MAX_SENSES; round++) {
      final int index = round;
      final List<Sense> next =
          entries.stream()
              .filter(entry -> entry.glosses().size() > index)
              .map(entry -> new Sense(entry, entry.glosses().get(index)))
              .toList();
      if (next.isEmpty()) {
        break;
      }
      senses.addAll(next.subList(0, Math.min(next.size(), MAX_SENSES - senses.size())));
    }
    return List.copyOf(senses);
  }
}
