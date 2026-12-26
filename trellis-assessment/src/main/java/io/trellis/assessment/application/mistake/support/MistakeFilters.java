package io.trellis.assessment.application.mistake.support;

import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.MistakeState;
import io.trellis.assessment.application.mistake.port.MistakeQueries;

/** Reads what a caller narrows the notebook by. */
public final class MistakeFilters {
  private static final int MAX_SEARCH = 200;
  private static final char SEPARATOR = ':';

  private MistakeFilters() {}

  /** An origin of no known shape names no place, so it matches nothing. */
  public static MistakeQueries.Filter of(
      final MistakeSource source,
      final String origin,
      final MistakeState state,
      final String search) {
    final String text = search == null || search.isBlank() ? null : search.strip();
    final String narrowed =
        text == null || text.length() <= MAX_SEARCH ? text : text.substring(0, MAX_SEARCH);
    if (origin == null || origin.isBlank()) {
      return new MistakeQueries.Filter(source, null, null, state, narrowed);
    }
    final int split = origin.indexOf(SEPARATOR);
    final MistakeSource type =
        split < 0
            ? null
            : switch (origin.substring(0, split)) {
              case "exam" -> MistakeSource.EXAM;
              case "video" -> MistakeSource.VIDEO;
              case "ownSet" -> MistakeSource.OWN_SET;
              default -> null;
            };
    return new MistakeQueries.Filter(
        source,
        type == null ? MistakeSource.EXAM : type,
        type == null ? "" : origin.substring(split + 1),
        state,
        narrowed);
  }
}
