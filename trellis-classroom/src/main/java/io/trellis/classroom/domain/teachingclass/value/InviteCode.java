package io.trellis.classroom.domain.teachingclass.value;

import io.trellis.classroom.api.error.ClassroomMessages;
import io.trellis.common.id.ShortCode;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** The {@link ShortCode} that lets a student join a class. */
public record InviteCode(String value) {

  public InviteCode {
    if (!ShortCode.isValid(value)) {
      throw new IllegalArgumentException(
          ClassroomMessages.INVITE_CODE_INVALID.formatted(ShortCode.LENGTH, ShortCode.ALPHABET));
    }
  }

  public static InviteCode random(final RandomGenerator random) {
    return new InviteCode(ShortCode.random(random).value());
  }

  /** What a student typed, or empty when it cannot be a code at all. */
  public static Optional<InviteCode> parse(final String typed) {
    return ShortCode.parse(typed).map(code -> new InviteCode(code.value()));
  }

  public String display() {
    return new ShortCode(value).display();
  }
}
