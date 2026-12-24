package io.trellis.learningcontent.application.review.support;

import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Reads the calendar's {@code month} ({@code YYYY-MM}) and {@code date} ({@code YYYY-MM-DD}). */
public final class CalendarInput {
  // Four-digit years from 0001: what both Java and the database hold.
  private static final Pattern MONTH = Pattern.compile("(?!0000)[0-9]{4}-[0-9]{2}");
  private static final Pattern DATE = Pattern.compile("(?!0000)[0-9]{4}-[0-9]{2}-[0-9]{2}");

  private CalendarInput() {}

  public static YearMonth month(final String value) {
    return parse(value, MONTH, YearMonth::parse, "month", "month must be a month, YYYY-MM");
  }

  public static LocalDate date(final String value) {
    return parse(value, DATE, LocalDate::parse, "date", "date must be a date, YYYY-MM-DD");
  }

  private static <T> T parse(
      final String value,
      final Pattern shape,
      final Function<String, T> parser,
      final String field,
      final String message) {
    if (shape.matcher(value).matches()) {
      try {
        return parser.apply(value);
      } catch (DateTimeException notOnTheCalendar) {
        // Reported below, like a value of the wrong shape.
      }
    }
    throw new ValidationException(
        List.of(new Violation(field, VideoValidationCodes.INVALID, message)));
  }
}
