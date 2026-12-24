package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaVideoAssignmentRepository implements VideoAssignmentRepository {
  private final VideoAssignmentJpaRepository assignments;
  private final VideoAssignmentClassJpaRepository classes;
  private final VideoAssignmentProgressJpaRepository progress;

  @Override
  public VideoAssignment create(final VideoAssignment assignment) {
    final VideoAssignmentEntity saved =
        assignments.saveAndFlush(VideoAssignmentEntities.toEntity(assignment));
    classes.saveAllAndFlush(
        assignment.classIds().stream()
            .map(classId -> VideoAssignmentEntities.toClassEntity(saved.getId(), classId))
            .toList());
    return VideoAssignmentEntities.toDomain(saved, assignment.classIds());
  }

  @Override
  public Optional<VideoAssignment> findById(final long id) {
    return assignments.findById(id).map(row -> withClasses(List.of(row)).getFirst());
  }

  @Override
  public List<VideoAssignment> ofOwner(final long ownerId) {
    return withClasses(assignments.findOfOwner(ownerId));
  }

  @Override
  public List<VideoAssignment> ofLesson(final long lessonId) {
    return withClasses(assignments.findOfLesson(lessonId));
  }

  @Override
  public List<VideoAssignment> ofLessons(final Collection<Long> lessonIds) {
    if (lessonIds.isEmpty()) {
      return List.of();
    }
    return withClasses(assignments.findOfLessons(lessonIds.toArray(Long[]::new)));
  }

  @Override
  public List<VideoAssignment> pastDueOfOwner(final long ownerId, final Instant now) {
    return withClasses(assignments.findPastDueOfOwner(ownerId, now));
  }

  @Override
  public List<Long> classIdsGivenBy(final long ownerId) {
    return classes.findClassIdsOfOwner(ownerId);
  }

  @Override
  public List<VideoAssignment> ofClass(final long classId) {
    return withClasses(assignments.findOfClass(classId));
  }

  @Override
  public List<VideoAssignment> ofClasses(final Collection<Long> classIds) {
    if (classIds.isEmpty()) {
      return List.of();
    }
    return withClasses(assignments.findOfClasses(classIds.toArray(Long[]::new)));
  }

  @Override
  public List<VideoAssignment> lockUnopened(final Instant now, final int limit) {
    return withClasses(assignments.lockUnopened(now, limit));
  }

  @Override
  public void markOpened(final long id, final Instant now) {
    assignments.markOpened(id, now);
  }

  @Override
  public List<AssignmentProgress> progressOf(final Collection<Long> assignmentIds) {
    if (assignmentIds.isEmpty()) {
      return List.of();
    }
    return progress.findOfAssignments(assignmentIds.toArray(Long[]::new)).stream()
        .map(VideoAssignmentEntities::toAssignmentProgress)
        .toList();
  }

  @Override
  public List<AssignmentProgress> progressOfStudent(
      final long studentId, final Collection<Long> assignmentIds) {
    if (assignmentIds.isEmpty()) {
      return List.of();
    }
    return progress.findOfStudentAmong(studentId, assignmentIds.toArray(Long[]::new)).stream()
        .map(VideoAssignmentEntities::toAssignmentProgress)
        .toList();
  }

  @Override
  public Map<Long, VideoAssignmentHeading> headingsOf(final Collection<Long> assignmentIds) {
    if (assignmentIds.isEmpty()) {
      return Map.of();
    }
    return assignments.findHeadings(assignmentIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                VideoAssignmentJpaRepository.Heading::getAssignmentId,
                row -> new VideoAssignmentHeading(row.getTitle(), row.getChannelName())));
  }

  private List<VideoAssignment> withClasses(final List<VideoAssignmentEntity> rows) {
    if (rows.isEmpty()) {
      return List.of();
    }
    final Map<Long, List<Long>> classIds =
        classes
            .findOfAssignments(rows.stream().map(VideoAssignmentEntity::getId).toArray(Long[]::new))
            .stream()
            .collect(
                Collectors.groupingBy(
                    VideoAssignmentClassEntity::getAssignmentId,
                    Collectors.mapping(
                        VideoAssignmentClassEntity::getClassId, Collectors.toList())));
    return rows.stream()
        .map(row -> VideoAssignmentEntities.toDomain(row, classIds.get(row.getId())))
        .toList();
  }
}
