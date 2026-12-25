package io.trellis.assessment.application.link.support;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.common.id.ShortCode;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Draws a code for a round that no round ever had. Anyone holding it gets in, so it comes from a
 * CSPRNG and the client never picks it.
 */
@Service
@RequiredArgsConstructor
public class RoundLinkCodes {
  /** 31^6 codes: a clash is rare, several in a row mean something else is wrong. */
  static final int MAX_TRIES = 8;

  private final LinkRepository linkRepository;
  private final SecureRandom random = new SecureRandom();

  public ExamRoundLink issue(
      final Long roundId, final boolean enabled, final Long createdBy, final Instant now) {
    for (int attempt = 0; attempt < MAX_TRIES; attempt++) {
      final Optional<ExamRoundLink> created =
          linkRepository.create(roundId, ShortCode.random(random), enabled, createdBy, now);
      if (created.isPresent()) {
        return created.get();
      }
    }
    throw new IllegalStateException(AssessmentMessages.LINK_CODE_EXHAUSTED.formatted(MAX_TRIES));
  }
}
