package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import java.util.Comparator;
import java.util.List;

/**
 * The sentences worth teaching again: enough students tried them and enough did badly. The largest
 * share of weak students comes first, then the lowest average score, then video order.
 */
public final class WeakSentences {
  public static final int MIN_PRACTISED = 3;
  public static final int MIN_WEAK = 2;
  // A sentence nobody wrote sorts as if everybody had written it perfectly.
  private static final double NO_SCORE = 100;

  private WeakSentences() {}

  public static List<Integer> of(final List<SentenceFigures> figures) {
    final Comparator<SentenceFigures> order =
        Comparator.<SentenceFigures>comparingDouble(
                item -> -(double) item.weak() / item.practised())
            .thenComparingDouble(
                item -> item.dictationAverage() == null ? NO_SCORE : item.dictationAverage())
            .thenComparingInt(SentenceFigures::cueIndex);
    return figures.stream()
        .filter(item -> item.practised() >= MIN_PRACTISED && item.weak() >= MIN_WEAK)
        .sorted(order)
        .map(SentenceFigures::cueIndex)
        .toList();
  }
}
