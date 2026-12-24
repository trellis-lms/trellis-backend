package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** What students did on assignments. */
public interface VideoAssignmentWorkRepository {
  Optional<AssignmentProgress> find(long assignmentId, long studentId);

  /**
   * The student's progress, started if this is the first write, held until the transaction ends so
   * that two devices queue.
   */
  AssignmentProgress lockOrStart(long assignmentId, long studentId, Instant now);

  void update(long assignmentId, long studentId, Instant completedAt, Instant now);

  /** The ids of the lesson words the student saved, in the order saved. */
  List<String> savedWordsOf(long assignmentId, long studentId);

  /** The progress row must exist. */
  void saveWords(long assignmentId, long studentId, List<String> wordIds, Instant now);

  List<SentenceProgress> sentencesOf(long assignmentId, long studentId);

  void save(SentenceProgress sentence);

  /** The assigned steps in which each student has done every key sentence, by student. */
  Map<Long, Set<LessonStep>> doneStepsOf(
      long assignmentId, Collection<Long> studentIds, List<Integer> keyCueIndexes);

  /** One statement over every key sentence; a sentence nobody touched is absent. */
  List<SentenceFigures> figuresOf(
      long assignmentId, Collection<Long> studentIds, List<Integer> keyCueIndexes, int shakyFrom);
}
