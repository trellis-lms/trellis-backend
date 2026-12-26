package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.application.videolesson.view.MyLessonProgressView;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.LessonProgress;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The rules every write of a student shares, and the write itself: check, hold the progress row,
 * change one sentence, and set the completion once. Runs inside the caller's transaction.
 */
@Service
@RequiredArgsConstructor
public class LessonWork {
  private final MyVideoAssignments assignments;
  private final VideoAssignmentWorkRepository workRepository;
  private final LessonQuizzes quizzes;
  private final VideoAssignmentRepository assignmentRepository;

  /**
   * @param progress held until the transaction ends
   */
  public record Sentence(
      VideoAssignment assignment,
      AssignmentProgress progress,
      LessonContent content,
      int cueIndex) {}

  /**
   * The caller's lesson, refused when nothing can be written to it now. The assignment is held, so
   * a write and a cancellation happen one after the other.
   */
  public MyVideoAssignments.Mine writable(
      final RequestContext ctx, final String id, final Instant now) {
    final MyVideoAssignments.Mine mine = assignments.require(ctx, id);
    if (mine.assignment().opensAt().isAfter(now)) {
      throw VideoLessonErrors.notOpen(id, mine.assignment().opensAt());
    }
    if (!mine.writable()) {
      throw VideoLessonErrors.classesArchived(id);
    }
    if (!assignmentRepository.holdUncancelled(mine.assignment().id())) {
      throw VideoLessonErrors.assignmentCancelled(id);
    }
    return mine;
  }

  /** Refuses a write the rules do not allow, then holds the student's progress. */
  public Sentence hold(
      final RequestContext ctx,
      final String id,
      final int cueIndex,
      final LessonStep step,
      final Instant now) {
    final MyVideoAssignments.Mine mine = writable(ctx, id, now);
    final VideoAssignment assignment = mine.assignment();
    if (!assignment.steps().contains(step)) {
      throw VideoLessonErrors.stepNotAssigned(step.name());
    }
    final LessonContent content = assignments.contentOf(assignment);
    if (!content.keyCueIndexes().contains(cueIndex)) {
      throw VideoLessonErrors.sentenceNotFound(cueIndex);
    }
    return new Sentence(
        assignment,
        workRepository.lockOrStart(assignment.id(), mine.studentId(), now),
        content,
        cueIndex);
  }

  /** Stores the next figures of the sentence and returns the progress that follows. */
  public MyLessonProgressView record(
      final Sentence sentence, final UnaryOperator<SentenceProgress> change, final Instant now) {
    final long assignmentId = sentence.assignment().id();
    final long studentId = sentence.progress().studentId();
    final SentenceProgress before =
        workRepository.sentencesOf(assignmentId, studentId).stream()
            .filter(item -> item.cueIndex() == sentence.cueIndex())
            .findFirst()
            .orElseGet(
                () -> SentenceProgress.none(assignmentId, studentId, sentence.cueIndex(), now));
    workRepository.save(change.apply(before));

    Instant completedAt = sentence.progress().completedAt();
    if (completedAt == null
        && LessonProgress.isComplete(
            sentence.assignment().steps(),
            sentence.content().keyCueIndexes(),
            workRepository.sentencesOf(assignmentId, studentId))) {
      completedAt = now;
    }
    workRepository.update(assignmentId, studentId, completedAt, now);
    return progressOf(sentence.assignment(), studentId);
  }

  public MyLessonProgressView progressOf(final VideoAssignment assignment, final long studentId) {
    final QuizStanding quiz =
        quizzes
            .standingsOf(List.of(assignment), List.of(studentId))
            .getOrDefault(assignment.id(), Map.of())
            .get(studentId);
    return VideoAssignmentMapper.toMyLessonProgressView(
        workRepository.sentencesOf(assignment.id(), studentId),
        workRepository.savedWordsOf(assignment.id(), studentId),
        workRepository
            .find(assignment.id(), studentId)
            .map(AssignmentProgress::completedAt)
            .orElse(null),
        assignment.dueAt(),
        quiz,
        quiz == null ? null : quizzes.headsOf(List.of(assignment)).get(assignment.quizRoundId()));
  }
}
