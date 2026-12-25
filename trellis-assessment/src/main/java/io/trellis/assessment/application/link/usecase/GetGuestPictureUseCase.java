package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.application.link.view.PictureLinkView;
import io.trellis.assessment.application.question.support.QuestionPictures;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.platform.media.api.MediaLinks;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A picture of a guest's own paper: one that a prompt or a choice of it shows, never one of an
 * explanation or an answer.
 */
@Service
@RequiredArgsConstructor
public class GetGuestPictureUseCase {
  private final GuestSeats seats;
  private final PaperAccess paperAccess;
  private final AttemptPapers papers;
  private final MediaLinks mediaLinks;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional
  @Observed(name = "guest-attempt.picture")
  public PictureLinkView execute(
      final String code,
      @Sensitive final String key,
      final String attemptId,
      final String mediaId) {
    final Guest guest = seats.require(code, key);
    final PaperAccess.OwnAttempt own =
        paperAccess.requireOwn(guest.taker(), attemptId, AssessmentErrors::examLinkNotFound);
    final boolean shown =
        papers
            .read(own.seen().round().questionSetId(), own.attempt().revision())
            .questions()
            .stream()
            .map(AttemptPapers.Question::body)
            .filter(Objects::nonNull)
            .flatMap(body -> QuestionPictures.refsOf(body).entrySet().stream())
            .anyMatch(
                refs ->
                    QuestionPictures.ON_THE_PAPER.contains(refs.getKey())
                        && refs.getValue().contains(mediaId));
    return Optional.of(mediaId)
        .filter(ignored -> shown)
        .map(id -> mediaLinks.linksTo(List.of(id)).get(id))
        .map(link -> new PictureLinkView(link.url(), link.expiresAt(), link.width(), link.height()))
        .orElseThrow(AssessmentErrors::examLinkNotFound);
  }
}
