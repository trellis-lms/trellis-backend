package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
class JpaVideoLessonRepository implements VideoLessonRepository {
  private static final TypeReference<List<LessonCue>> CUE_LIST = new TypeReference<>() {};
  private static final TypeReference<List<Integer>> INDEX_LIST = new TypeReference<>() {};
  private static final TypeReference<List<LessonWord>> WORD_LIST = new TypeReference<>() {};

  private final VideoLessonJpaRepository lessons;
  private final VideoLessonRevisionJpaRepository revisions;
  private final JsonMapper json;

  @Override
  public VideoLesson create(final VideoLesson lesson, final LessonContent draft) {
    final long id =
        lessons.insert(
            lesson.ownerId(),
            lesson.videoId(),
            lesson.title(),
            lesson.channelName(),
            lesson.language(),
            lesson.durationSeconds(),
            lesson.keySentenceCount(),
            lesson.wordCount(),
            json.writeValueAsString(draft),
            VideoLessonEntities.searchText(lesson),
            lesson.createdAt());
    return findById(id).orElseThrow();
  }

  @Override
  public List<VideoLesson> findByIds(final Collection<Long> ids) {
    return lessons.findAllById(ids).stream().map(VideoLessonEntities::toDomain).toList();
  }

  @Override
  public Optional<VideoLesson> findById(final long id) {
    return lessons.findById(id).map(VideoLessonEntities::toDomain);
  }

  @Override
  public Optional<VideoLesson> lockById(final long id) {
    return lessons.lockById(id).map(VideoLessonEntities::toDomain);
  }

  @Override
  public Map<String, Integer> countByLanguage(final long ownerId) {
    final Map<String, Integer> counts = new LinkedHashMap<>();
    lessons
        .countByLanguage(ownerId)
        .forEach(count -> counts.put(count.getLanguage(), Math.toIntExact(count.getLessons())));
    return counts;
  }

  @Override
  public Optional<LessonContent> findDraft(final long id) {
    return lessons.findDraft(id).map(draft -> json.readValue(draft, LessonContent.class));
  }

  @Override
  public Optional<LessonContent> findRevision(final VideoLesson lesson) {
    return findRevision(lesson, lesson.latestRevision());
  }

  @Override
  public Optional<LessonContent> findRevision(final VideoLesson lesson, final int number) {
    return revisions
        .find(lesson.id(), number)
        .map(revision -> toContent(lesson.videoId(), revision));
  }

  @Override
  public boolean saveDraft(final VideoLesson next, final LessonContent draft) {
    return update(next, json.writeValueAsString(draft));
  }

  @Override
  public boolean dropDraft(final VideoLesson next) {
    return update(next, null);
  }

  @Override
  public boolean saveRevision(
      final VideoLesson next, final LessonContent content, final Instant now) {
    // The guarded update goes first: a concurrent save waits on the row and then writes nothing.
    if (!update(next, null)) {
      return false;
    }
    revisions.append(
        next.id(),
        next.latestRevision(),
        content.title(),
        content.channelName(),
        content.language(),
        content.durationSeconds(),
        content.transcriptId() == null ? null : Long.valueOf(content.transcriptId()),
        json.writeValueAsString(content.cues()),
        json.writeValueAsString(content.keyCueIndexes()),
        json.writeValueAsString(content.words()),
        content.convertedFrom(),
        content.readingStyle() == null ? null : content.readingStyle().name(),
        now);
    return true;
  }

  @Override
  public boolean deleteUnsaved(final long id, final long expectedVersion) {
    return lessons.deleteUnsaved(id, expectedVersion) > 0;
  }

  @Override
  public void setEmbedRefused(final long id, final boolean refused) {
    lessons.setEmbedRefused(id, refused);
  }

  private boolean update(final VideoLesson next, final String draft) {
    return lessons.updateIfVersionMatches(
            next.id(),
            next.title(),
            next.channelName(),
            next.language(),
            next.durationSeconds(),
            next.keySentenceCount(),
            next.wordCount(),
            next.latestRevision(),
            draft,
            next.draftSavedAt(),
            VideoLessonEntities.searchText(next),
            next.version(),
            next.updatedAt())
        > 0;
  }

  private LessonContent toContent(final String videoId, final VideoLessonRevisionEntity revision) {
    final VideoLessonRevisionJpaRepository.Documents documents =
        revisions.findDocuments(revision.getId()).orElseThrow();
    return new LessonContent(
        videoId,
        revision.getTitle(),
        revision.getChannelName(),
        revision.getDurationSeconds(),
        revision.getLanguage(),
        revision.getTranscriptId() == null ? null : String.valueOf(revision.getTranscriptId()),
        json.readValue(documents.getCues(), CUE_LIST),
        json.readValue(documents.getKeyCueIndexes(), INDEX_LIST),
        json.readValue(documents.getWords(), WORD_LIST),
        revision.getConvertedFrom(),
        revision.getReadingStyle());
  }
}
