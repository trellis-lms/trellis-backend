package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
class JpaVideoAssignmentWorkRepository implements VideoAssignmentWorkRepository {
  private final VideoAssignmentProgressJpaRepository progress;
  private final VideoAssignmentSentenceJpaRepository sentences;
  private final JsonMapper json;

  @Override
  public Optional<AssignmentProgress> find(final long assignmentId, final long studentId) {
    return progress
        .findOfStudent(assignmentId, studentId)
        .map(VideoAssignmentEntities::toAssignmentProgress);
  }

  @Override
  public AssignmentProgress lockOrStart(
      final long assignmentId, final long studentId, final Instant now) {
    progress.start(assignmentId, studentId, now);
    return VideoAssignmentEntities.toAssignmentProgress(
        progress.lockOfStudent(assignmentId, studentId));
  }

  @Override
  public void update(
      final long assignmentId, final long studentId, final Instant completedAt, final Instant now) {
    progress.complete(assignmentId, studentId, completedAt, now);
  }

  @Override
  public List<String> savedWordsOf(final long assignmentId, final long studentId) {
    return progress
        .findSavedWords(assignmentId, studentId)
        .map(words -> List.of(json.readValue(words, String[].class)))
        .orElse(List.of());
  }

  @Override
  public void saveWords(
      final long assignmentId,
      final long studentId,
      final List<String> wordIds,
      final Instant now) {
    progress.saveWords(assignmentId, studentId, json.writeValueAsString(wordIds), now);
  }

  @Override
  public List<SentenceProgress> sentencesOf(final long assignmentId, final long studentId) {
    return sentences.findOfStudent(assignmentId, studentId).stream()
        .map(VideoAssignmentEntities::toSentenceProgress)
        .toList();
  }

  @Override
  public void save(final SentenceProgress sentence) {
    sentences.upsert(
        sentence.assignmentId(),
        sentence.studentId(),
        sentence.cueIndex(),
        sentence.watchedAt(),
        sentence.selfRating() == null ? null : sentence.selfRating().name(),
        sentence.shadowTries(),
        sentence.dictationBest(),
        sentence.dictationTries(),
        sentence.updatedAt());
  }

  @Override
  public Map<Long, Set<LessonStep>> doneStepsOf(
      final long assignmentId,
      final Collection<Long> studentIds,
      final List<Integer> keyCueIndexes) {
    if (studentIds.isEmpty()) {
      return Map.of();
    }
    final int all = keyCueIndexes.size();
    return sentences
        .countSteps(
            assignmentId, studentIds.toArray(Long[]::new), keyCueIndexes.toArray(Integer[]::new))
        .stream()
        .collect(
            Collectors.toMap(
                VideoAssignmentSentenceJpaRepository.StepCount::getStudentId,
                count -> {
                  final Set<LessonStep> done = EnumSet.noneOf(LessonStep.class);
                  if (count.getWatched() == all) {
                    done.add(LessonStep.WATCH);
                  }
                  if (count.getShadowed() == all) {
                    done.add(LessonStep.SHADOW);
                  }
                  if (count.getDictated() == all) {
                    done.add(LessonStep.DICTATION);
                  }
                  return done;
                }));
  }

  @Override
  public List<SentenceFigures> figuresOf(
      final long assignmentId,
      final Collection<Long> studentIds,
      final List<Integer> keyCueIndexes,
      final int shakyFrom) {
    return sentences
        .findFigures(
            assignmentId,
            studentIds.toArray(Long[]::new),
            keyCueIndexes.toArray(Integer[]::new),
            shakyFrom)
        .stream()
        .map(
            row ->
                new SentenceFigures(
                    row.getCueIndex(),
                    Math.toIntExact(row.getPractised()),
                    Math.toIntExact(row.getHard()),
                    Math.toIntExact(row.getWeak()),
                    row.getDictationAverage()))
        .toList();
  }
}
