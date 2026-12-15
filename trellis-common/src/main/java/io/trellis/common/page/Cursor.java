package io.trellis.common.page;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.validation.Checks;
import java.util.List;

/**
 * Decoded keyset position: the sort-key values of the last row of the previous page, in ORDER BY
 * order, as strings. The last key is always the row id, so ties never repeat or skip rows.
 */
public record Cursor(List<String> keys) {
  public Cursor {
    Checks.notNull(keys, CommonMessages.Fields.KEYS);
    if (keys.isEmpty()) {
      throw new IllegalArgumentException(CommonMessages.CURSOR_WITHOUT_KEYS);
    }
    keys = List.copyOf(keys);
  }

  public static Cursor of(String... keys) {
    return new Cursor(List.of(keys));
  }

  public String key(int index) {
    return keys.get(index);
  }
}
