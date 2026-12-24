package io.trellis.learningcontent.application.videolesson.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.support.WordCards;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.application.videolesson.support.LessonWork;
import io.trellis.learningcontent.application.videolesson.support.MyVideoAssignments;
import io.trellis.learningcontent.application.videolesson.view.MyLessonProgressView;
import io.trellis.learningcontent.domain.review.policy.Lemmas;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Un-saves a word the student saved in this lesson. Its sentence leaves the card, and the card goes
 * only if it was never answered and has no sentence left.
 */
@Service
@RequiredArgsConstructor
public class RemoveLessonWordUseCase {
  private final LessonWork work;
  private final MyVideoAssignments assignments;
  private final VideoLearners learners;
  private final WordCards wordCards;
  private final VideoAssignmentWorkRepository workRepository;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video-assignment.word.remove")
  public MyLessonProgressView execute(
      final RequestContext ctx, final String id, final String wordId) {
    final Instant now = DatabaseInstants.now(clock);
    final VideoLearner learner = learners.resolve(ctx);
    final MyVideoAssignments.Mine mine = work.writable(ctx, id, now);
    final VideoAssignment assignment = mine.assignment();
    final LessonContent content = assignments.contentOf(assignment);
    final LessonWord word =
        content.words().stream()
            .filter(item -> item.id().equals(wordId))
            .findFirst()
            .orElseThrow(() -> VideoLessonErrors.wordNotFound(wordId));

    workRepository.lockOrStart(assignment.id(), mine.studentId(), now);
    final List<String> saved =
        new ArrayList<>(workRepository.savedWordsOf(assignment.id(), mine.studentId()));
    if (saved.remove(wordId)) {
      workRepository.saveWords(assignment.id(), mine.studentId(), saved, now);
      final String lemma = Lemmas.of(word.word(), content.language());
      // Another saved word of the same sentence and base form still needs it.
      final boolean stillNeeded =
          content.words().stream()
              .anyMatch(
                  other ->
                      saved.contains(other.id())
                          && other.cueIndex() == word.cueIndex()
                          && Lemmas.of(other.word(), content.language()).equals(lemma));
      if (!stillNeeded) {
        wordCards.removeSentence(
            learner.id(),
            content.language(),
            lemma,
            content.videoId(),
            content.cues().get(word.cueIndex()).startMs());
      }
    }
    return work.progressOf(assignment, mine.studentId());
  }
}
