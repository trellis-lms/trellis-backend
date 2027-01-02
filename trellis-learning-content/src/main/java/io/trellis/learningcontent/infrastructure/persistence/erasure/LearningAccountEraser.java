package io.trellis.learningcontent.infrastructure.persistence.erasure;

import io.trellis.learningcontent.api.event.ReviewWordSavedV1;
import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import io.trellis.platform.erasure.SharedRecords;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Study data goes. Lessons and courses a teacher wrote stay; running assignments stop. */
@Repository
@RequiredArgsConstructor
class LearningAccountEraser implements AccountDataEraser {
  private static final String CARD_ID_FIELD = "cardId";

  private final LearningErasureRepository rows;
  private final SharedRecords shared;

  @Override
  public boolean holdsData(final long userId) {
    return rows.holdsData(userId);
  }

  @Override
  public void erase(final ErasureSubject subject) {
    final long userId = subject.userId();

    // Queued events of saved words carry the word and its sentence; find them before the cards go.
    shared.deleteEventsOfType(ReviewWordSavedV1.EVENT_TYPE, CARD_ID_FIELD, rows.cardIds(userId));
    rows.deleteReviewLog(userId);
    rows.deleteCardSources(userId);
    rows.deleteCards(userId);
    rows.deletePracticeBlanks(userId);
    rows.deletePracticeAnswers(userId);
    rows.deleteNotes(userId);
    rows.deleteLibrary(userId);
    rows.deleteVideoStudyDays(userId);
    rows.deletePracticeStudyDays(userId);
    rows.deleteTranscriptUsage(userId);
    rows.deleteTranslationUsage(userId);
    rows.forgetContributor(userId);
    rows.deleteLearner(userId);
    rows.cancelAssignments(userId, subject.now());
  }
}
