package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.link.support.GuestDetailsRules;
import io.trellis.assessment.application.link.view.GuestContact;
import io.trellis.assessment.application.link.view.GuestKeyView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.id.ShortCode;
import io.trellis.platform.security.crypto.OpaqueKeys;
import java.security.SecureRandom;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Makes a guest of a person who typed their name behind a working link of an open round. They hold
 * no seat until their first start.
 */
@Service
@RequiredArgsConstructor
public class CreateGuestUseCase {
  private final LinkRepository linkRepository;
  private final RoundRepository roundRepository;
  private final GuestRepository guestRepository;
  private final RoundClock clock;
  private final SecureRandom random = new SecureRandom();

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional
  @Observed(name = "guest-exam-link.create-guest")
  public GuestKeyView execute(
      final String code, @Sensitive final String name, @Sensitive final String email) {
    final ExamRoundLink link =
        ShortCode.parse(code)
            .flatMap(linkRepository::findByCode)
            .filter(ExamRoundLink::enabled)
            .orElseThrow(AssessmentErrors::examLinkNotFound);
    final ExamRound round = roundRepository.findById(link.roundId()).orElseThrow();
    final Instant now = clock.now();
    if (round.stateAt(now) != RoundState.OPEN) {
      throw AssessmentErrors.roundState(round.id().toString(), round.stateAt(now));
    }
    final GuestContact contact = GuestDetailsRules.require(name, email);
    final String key = OpaqueKeys.random(random);
    guestRepository.create(round.id(), link.id(), contact, OpaqueKeys.hash(key), now);
    return new GuestKeyView(key);
  }
}
