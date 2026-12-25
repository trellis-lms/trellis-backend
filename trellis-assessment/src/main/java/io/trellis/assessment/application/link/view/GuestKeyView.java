package io.trellis.assessment.application.link.view;

import jakarta.validation.constraints.NotNull;

/** A new guest's key, told this once: only its hash is kept. */
public record GuestKeyView(@NotNull String key) {
  /** Without the key, which never reaches a log. */
  @Override
  public String toString() {
    return "GuestKeyView[redacted]";
  }
}
