package io.trellis.assessment.infrastructure.persistence.erasure;

import io.trellis.assessment.AssessmentModule;
import io.trellis.assessment.application.selfstudy.support.PracticeSetPictures;
import io.trellis.notification.api.InboxItems;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import io.trellis.platform.erasure.SharedRecords;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Scores and choice answers stay in the teacher's records, typed words and devices do not. Own
 * study data goes. A teacher's content stays, because students' work hangs on it; only what is
 * still running stops.
 */
@Repository
@RequiredArgsConstructor
class AssessmentAccountEraser implements AccountDataEraser {
  private static final String TARGET_ID_FIELD = "targetId";

  private final AssessmentErasureRepository rows;
  private final InboxItems inbox;
  private final SharedRecords shared;

  @Override
  public boolean holdsData(final long userId) {
    return rows.holdsData(userId);
  }

  @Override
  public void erase(final ErasureSubject subject) {
    final long userId = subject.userId();
    final Instant now = subject.now();

    eraseNoticesOfHandIns(userId);
    erasePapers(userId, now);
    eraseOwnStudy(userId);
    stopTeaching(userId, now);
  }

  /** The teacher's notice of a hand-in carries the student's name. */
  private void eraseNoticesOfHandIns(final long userId) {
    final List<Long> attempts = rows.attemptIds(userId);
    if (attempts.isEmpty()) {
      return;
    }

    shared.deleteNoticeEvents(
        InboxItemKind.HAND_IN.name(),
        TARGET_ID_FIELD,
        attempts.stream().map(String::valueOf).toList());
    inbox.renameByTargets(
        InboxItemKind.HAND_IN, InboxTargetType.EXAM_ATTEMPT, attempts, ErasureSubject.DELETED_NAME);
  }

  private void erasePapers(final long userId, final Instant now) {
    final String erased = ErasureSubject.ERASED_TEXT;

    rows.eraseTypedAnswers(userId, erased);
    rows.eraseFeedback(userId);
    rows.eraseGradeReasons(userId, erased);
    rows.clearAttemptAddresses(userId);
    rows.clearAttemptDevices(userId, now);
    rows.deleteDeviceLocks(userId);
    rows.eraseDeviceEvents(userId, erased);
    rows.clearAliases(userId);
    rows.eraseRoundEventReasons(userId, erased);
    rows.removeUnstartedSeats(userId);
  }

  // Mistake papers stay: they hold dates only, and without them the notebook would be rebuilt.
  private void eraseOwnStudy(final long userId) {
    shared.removePictureReferences(
        AssessmentModule.NAME, PracticeSetPictures.OWNER_TYPE, rows.practiceSetIds(userId));
    rows.deleteMistakeEvents(userId);
    rows.deleteMistakeItems(userId);
    rows.deleteGameBests(userId);
    rows.deleteGameRuns(userId);
    rows.deleteMocks(userId);
    rows.deleteRunChoices(userId);
    rows.deleteRunAnswers(userId);
    rows.deleteRuns(userId);
    rows.deletePracticeSets(userId);
    rows.deleteReceivedShares(userId);
    rows.deleteChallengeTickets(userId);
  }

  private void stopTeaching(final long userId, final Instant now) {
    rows.closeOpenRounds(userId, now);
    rows.cancelScheduledRounds(userId, now);
    rows.retireExamLinks(userId, now);
    rows.cancelLiveChallenges(userId, now);
  }
}
