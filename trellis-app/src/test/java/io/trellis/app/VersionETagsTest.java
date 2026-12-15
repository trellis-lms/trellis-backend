package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.web.rest.VersionETags;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class VersionETagsTest {
  @ParameterizedTest
  @MethodSource("validTags")
  void parsesTheSupportedVersionTags(final String tag, final long expected) {
    // When
    val version = VersionETags.parse(tag, PlatformErrorCode.PRECONDITION_FAILED);

    // Then
    assertEquals(expected, version);
  }

  @ParameterizedTest
  @MethodSource("invalidTags")
  void rejectsInvalidTagsWithTheCallersErrorCode(final String tag) {
    // When
    val error =
        assertThrows(
            TrellisException.class,
            () -> VersionETags.parse(tag, PlatformErrorCode.PRECONDITION_FAILED));

    // Then
    assertSame(PlatformErrorCode.PRECONDITION_FAILED, error.errorCode());
  }

  private static Stream<Arguments> validTags() {
    return Stream.of(
        Arguments.of("\"0\"", 0L),
        Arguments.of("\"7\"", 7L),
        Arguments.of("W/\"7\"", 7L),
        Arguments.of("  W/\"007\"\t\r\n", 7L),
        Arguments.of("\"999999999999999999\"", 999_999_999_999_999_999L),
        Arguments.of("\"000000000000000000\"", 0L));
  }

  private static Stream<String> invalidTags() {
    return Stream.of(
        null,
        "",
        " ",
        "\"",
        "\"\"",
        "7",
        "*",
        "W/",
        "W/\"\"",
        "w/\"7\"",
        "W/ \"7\"",
        "W/W/\"7\"",
        "\"+7\"",
        "\"-7\"",
        "\" 7\"",
        "\"7 \"",
        "\"7\n8\"",
        "\"7.0\"",
        "\"٧\"",
        "\"７\"",
        "\"7\",\"8\"",
        "\"7\"suffix",
        "prefix\"7\"",
        "\"7",
        "7\"",
        "\"1000000000000000000\"",
        "\"0000000000000000000\"");
  }
}
