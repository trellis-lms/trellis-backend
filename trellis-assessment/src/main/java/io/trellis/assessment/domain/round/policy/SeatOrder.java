package io.trellis.assessment.domain.round.policy;

import io.trellis.assessment.domain.gradebook.policy.SearchFold;
import io.trellis.assessment.domain.round.model.Taker;
import java.util.Comparator;
import java.util.function.Function;

/**
 * The order of a round's seats, wherever a teacher walks them: by name as it is searched, then by
 * seat key, so that equal names keep their places. The paged list orders the same way in SQL.
 */
public final class SeatOrder {
  private SeatOrder() {}

  public static String sortName(final String name) {
    return SearchFold.fold(name);
  }

  public static Comparator<Taker> byName(final Function<Taker, String> nameOf) {
    return Comparator.comparing((Taker taker) -> sortName(nameOf.apply(taker)))
        .thenComparingLong(Taker::seatKey);
  }
}
