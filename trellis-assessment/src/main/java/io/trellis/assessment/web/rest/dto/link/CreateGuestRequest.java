package io.trellis.assessment.web.rest.dto.link;

/**
 * What a guest types before starting.
 *
 * @param email may be left out
 */
public record CreateGuestRequest(String name, String email) {
  /** Without the name and the email, which never reach a log. */
  @Override
  public String toString() {
    return "CreateGuestRequest[redacted]";
  }
}
