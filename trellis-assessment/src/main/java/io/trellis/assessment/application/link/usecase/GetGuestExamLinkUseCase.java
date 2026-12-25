package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.ExamLinkViewer;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.link.support.ExamLinkSummaries;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.application.link.view.ExamLinkView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.GuestRounds;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.id.ShortCode;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a guest finds behind a link, with or without a key. A code that is off or replaced opens its
 * round only for a guest who has started it; for anyone else it is as if it never existed.
 */
@Service
@RequiredArgsConstructor
public class GetGuestExamLinkUseCase {
  private final LinkRepository linkRepository;
  private final RoundRepository roundRepository;
  private final GuestSeats seats;
  private final GuestRounds guestRounds;
  private final ExamLinkSummaries summaries;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional
  @Observed(name = "guest-exam-link.read")
  public ExamLinkView execute(final String code, @Sensitive final String key) {
    final ExamRoundLink link =
        ShortCode.parse(code)
            .flatMap(linkRepository::findByCode)
            .orElseThrow(AssessmentErrors::examLinkNotFound);
    final Guest guest = seats.find(code, key).orElse(null);
    if (!link.enabled() && !started(guest)) {
      throw AssessmentErrors.examLinkNotFound();
    }
    final ExamRound round = roundRepository.findById(link.roundId()).orElseThrow();
    return guest == null
        ? summaries.of(round, ExamLinkViewer.NEW, null, null)
        : summaries.of(
            round,
            ExamLinkViewer.SEATED,
            guestRounds.lineOf(guest.taker(), round.id()).orElse(null),
            guest.name());
  }

  private boolean started(final Guest guest) {
    return guest != null
        && Optional.ofNullable(
                roundRepository
                    .participationOf(guest.taker(), List.of(guest.roundId()))
                    .get(guest.roundId()))
            .map(row -> row.startedAt() != null)
            .orElse(false);
  }
}
