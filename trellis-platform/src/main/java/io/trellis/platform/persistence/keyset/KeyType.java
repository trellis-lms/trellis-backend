package io.trellis.platform.persistence.keyset;

import java.time.Instant;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;

/** How a sort key travels through the cursor (always as a string) and back into a SQL parameter. */
@RequiredArgsConstructor
public enum KeyType {
  TIMESTAMP(text -> java.sql.Timestamp.from(Instant.parse(text))),
  LONG(Long::valueOf),
  STRING(text -> text);

  private final Function<String, Object> parser;

  Object toParameter(String text) {
    return parser.apply(text);
  }
}
