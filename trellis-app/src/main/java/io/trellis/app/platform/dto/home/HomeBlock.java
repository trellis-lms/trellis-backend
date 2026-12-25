package io.trellis.app.platform.dto.home;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;

/**
 * One block of a home page.
 *
 * @param available false when this block could not be read; the others are unaffected
 * @param data absent when unavailable
 */
public record HomeBlock<T>(
    @NotNull boolean available, @JsonInclude(JsonInclude.Include.NON_NULL) T data) {

  public static <T> HomeBlock<T> of(final T data) {
    return new HomeBlock<>(true, data);
  }

  public static <T> HomeBlock<T> unavailable() {
    return new HomeBlock<>(false, null);
  }
}
