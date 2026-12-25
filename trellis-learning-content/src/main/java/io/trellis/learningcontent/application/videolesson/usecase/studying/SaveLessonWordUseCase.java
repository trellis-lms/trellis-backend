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
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardSource;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.LessonDeck;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.TopicChoice;
import io.trellis.learningcontent.domain.review.policy.Lemmas;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Puts a word of the lesson into the student's review: one card in the lesson's deck, or, for a
 * word they already have, this sentence added to that card. Saving again changes nothing.
 */
@Service
@RequiredArgsConstructor
public class SaveLessonWordUseCase {
  private final LessonWork work;
  private final MyVideoAssignments assignments;
  private final VideoLearners learners;
  private final WordCards wordCards;
  private final VideoAssignmentWorkRepository workRepository;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video-assignment.word.save")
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

    // Lock order: the progress, then the card.
    workRepository.lockOrStart(assignment.id(), mine.studentId(), now);
    final LessonCue cue = content.cues().get(word.cueIndex());
    final String lemma = Lemmas.of(word.word(), content.language());
    wordCards.save(
        ctx,
        learner.id(),
        content.language(),
        lemma,
        word.meaning(),
        () -> draft(learner, assignment, content, word, lemma, now),
        new CardSource(
            null,
            null,
            learner.id(),
            cue.text().strip(),
            new YoutubeVideoId(content.videoId()),
            content.transcriptId() == null ? null : Long.valueOf(content.transcriptId()),
            cue.startMs(),
            cue.endMs(),
            now),
        now);

    final List<String> saved =
        new ArrayList<>(workRepository.savedWordsOf(assignment.id(), mine.studentId()));
    if (!saved.contains(wordId)) {
      saved.add(wordId);
      workRepository.saveWords(assignment.id(), mine.studentId(), saved, now);
    }
    return work.progressOf(assignment, mine.studentId());
  }

  private static ReviewCard draft(
      final VideoLearner learner,
      final VideoAssignment assignment,
      final LessonContent content,
      final LessonWord word,
      final String lemma,
      final Instant now) {
    return new ReviewCard(
        null,
        learner.id(),
        CardType.WORD,
        new LanguageCode(content.language()),
        lemma,
        word.word(),
        word.meaning(),
        "",
        null,
        null,
        null,
        TopicChoice.AUTOMATIC,
        List.of(),
        DeckKind.LESSON,
        new LessonDeck(assignment.lessonId(), content.title()),
        null,
        CardSchedule.fresh(now),
        null,
        null,
        now,
        now,
        0);
  }
}
