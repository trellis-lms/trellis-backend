package io.trellis.common.page;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;

/**
 * The page-size rule of the operator APIs, enforced below the controller so every caller and test
 * shares it.
 */
public final class PageSize {
  /** Kept as text as well, because a controller annotation needs a compile-time constant. */
  public static final int DEFAULT = 50;

  public static final String DEFAULT_TEXT = "50";
  public static final int MAX = 100;

  private PageSize() {}

  public static void require(final int first) {
    if (first < 1 || first > MAX) {
      throw new TrellisException(
          PlatformErrorCode.INVALID_PAGE_SIZE,
          CommonMessages.PAGE_SIZE_OUT_OF_RANGE.formatted(MAX));
    }
  }
}
