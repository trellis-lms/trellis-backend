package io.trellis.common.validation;

import io.trellis.common.error.CommonMessages;

/**
 * One broken rule.
 *
 * @param field dotted path of the offending input ({@code title}, {@code items[2].qty}); empty for
 *     object-level
 * @param code stable machine code ({@code TOO_LONG}); clients translate it
 * @param message developer-facing English hint; never contains the submitted value
 */
public record Violation(String field, String code, String message) {
  public Violation {
    Checks.notNull(field, CommonMessages.Fields.FIELD);
    Checks.notNull(code, CommonMessages.Fields.CODE);
    Checks.notNull(message, CommonMessages.Fields.MESSAGE);
  }
}
