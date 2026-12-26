package io.trellis.learningcontent.application.videolesson.usecase.assigning;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.RoundHead;
import io.trellis.assessment.api.RoundStandings;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranscriptFailureCode;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentNotices;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentRules;
import io.trellis.learningcontent.domain.videolesson.value.AssignmentTerms;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives the last saved revision of a lesson to classes. The classes are held against archiving and
 * then the lesson row is locked, so two assignments of one lesson queue and the second sees the
 * first. A lesson that opens now is announced in the same transaction.
 */
@Service
@RequiredArgsConstructor
public class AssignVideoLessonUseCase {
  static final String AUDIT_ACTION = "video-lesson.assigned";

  private final ClassRoster classRoster;
  private final VideoLessonLoader lessons;
  private final VideoLessonRepository lessonRepository;
  private final VideoTranscriptRepository transcriptRepository;
  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentNotices notices;
  private final VideoAssignmentViews views;
  private final RoundStandings roundStandings;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = VideoAssignment.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "video-lesson.assign")
  public VideoAssignmentView execute(
      final RequestContext ctx,
      final String lessonId,
      final AssignmentTerms terms,
      final String idempotencyKey) {
    final Violations violations = new Violations();
    AssignmentRules.check(terms, DatabaseInstants.now(clock), violations);
    violations.throwIfAny();
    final List<Long> classIds = terms.classIds().stream().map(this::classId).toList();

    // Lock order: classes, then the lesson.
    final Map<Long, ClassHead> heads = classRoster.lockClasses(classIds);
    final VideoLesson lesson = lessons.requireOwnedForUpdate(ctx, lessonId);
    requirePlayable(lesson);
    for (final Long classId : classIds) {
      final ClassHead head = heads.get(classId);
      if (head == null || !head.ownerId().equals(lesson.ownerId())) {
        throw VideoLessonErrors.classNotFound(classId.toString());
      }
      if (head.archived()) {
        throw VideoLessonErrors.classArchived(classId.toString());
      }
    }
    final Long quizRoundId = requireUsableQuiz(terms.quizRoundId(), lesson.ownerId(), classIds);
    final Instant now = DatabaseInstants.now(clock);
    requireNotGiven(lesson, classIds, heads, now);

    final VideoAssignment created =
        assignmentRepository.create(
            new VideoAssignment(
                null,
                lesson.ownerId(),
                lesson.id(),
                lesson.latestRevision(),
                classIds,
                terms.opensAt(),
                terms.dueAt(),
                terms.steps(),
                quizRoundId,
                null,
                now,
                null,
                0));
    if (created.isDueToOpen(now)) {
      notices.open(ctx, created, now);
    }
    return views.of(List.of(created), now).getFirst();
  }

  /** The teacher's own exam round, given to all these classes and still to be taken. */
  private Long requireUsableQuiz(final String id, final Long ownerId, final List<Long> classIds) {
    if (id == null) {
      return null;
    }
    final Long roundId;
    try {
      roundId = EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.quizNotFound(id);
    }
    final RoundHead head = roundStandings.heads(List.of(roundId)).get(roundId);
    if (head == null || !head.ownerId().equals(ownerId)) {
      throw VideoLessonErrors.quizNotFound(id);
    }
    if (!head.forClasses() || !head.takesWork() || !head.classIds().containsAll(classIds)) {
      throw VideoLessonErrors.quizNotUsable(id);
    }
    return roundId;
  }

  private Long classId(final String id) {
    try {
      return EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.classNotFound(id);
    }
  }

  private void requirePlayable(final VideoLesson lesson) {
    final String id = lesson.id().toString();
    if (!lesson.isSaved()) {
      throw VideoLessonErrors.notSaved(id);
    }
    final String transcriptId = lessonRepository.findRevision(lesson).orElseThrow().transcriptId();
    final boolean transcriptRefused =
        transcriptId != null
            && transcriptRepository
                .findById(Long.parseLong(transcriptId))
                .filter(
                    transcript -> transcript.failureCode() == TranscriptFailureCode.EMBED_DISABLED)
                .isPresent();
    if (lesson.embedRefused() || transcriptRefused) {
      throw VideoLessonErrors.embedRefused(id);
    }
  }

  private void requireNotGiven(
      final VideoLesson lesson,
      final List<Long> classIds,
      final Map<Long, ClassHead> heads,
      final Instant now) {
    final List<VideoAssignment> blocking =
        assignmentRepository.ofLesson(lesson.id()).stream()
            .filter(assignment -> assignment.isLive(now) && assignment.isGivenToAnyOf(classIds))
            .toList();
    if (blocking.isEmpty()) {
      return;
    }
    final List<String> names =
        classIds.stream()
            .filter(
                classId ->
                    blocking.stream()
                        .anyMatch(assignment -> assignment.classIds().contains(classId)))
            .map(classId -> heads.get(classId).name())
            .toList();
    // The last of the due dates: only then are all these classes free.
    throw VideoLessonErrors.alreadyGiven(
        names, blocking.stream().map(VideoAssignment::dueAt).max(Instant::compareTo).orElseThrow());
  }
}
