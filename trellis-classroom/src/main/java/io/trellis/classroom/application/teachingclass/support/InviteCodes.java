package io.trellis.classroom.application.teachingclass.support;

import io.trellis.classroom.api.error.ClassroomMessages;
import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Draws a fresh code for a new invite. A code is the only secret a student needs, so it comes from
 * a CSPRNG and the client never picks it.
 */
@Service
@RequiredArgsConstructor
public class InviteCodes {
  /** 31^6 codes: a clash is rare, several in a row mean something else is wrong. */
  static final int MAX_TRIES = 8;

  private final ClassInviteRepository inviteRepository;
  private final SecureRandom random = new SecureRandom();

  public ClassInvite issue(final Long classId, final Long createdBy, final Instant now) {
    final Instant expiresAt = now.plus(ClassInvite.LIFETIME);
    for (int attempt = 0; attempt < MAX_TRIES; attempt++) {
      final Optional<ClassInvite> created =
          inviteRepository.create(classId, InviteCode.random(random), expiresAt, createdBy, now);
      if (created.isPresent()) {
        return created.get();
      }
    }
    throw new IllegalStateException(ClassroomMessages.INVITE_CODE_EXHAUSTED.formatted(MAX_TRIES));
  }
}
