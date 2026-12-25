package io.trellis.learningcontent.application.videolesson.mapper;

import io.trellis.classroom.api.ClassHead;
import io.trellis.learningcontent.api.HomeLesson;
import io.trellis.learningcontent.application.video.mapper.TranscriptReadingMapper;
import io.trellis.learningcontent.application.videolesson.view.LessonContentView;
import io.trellis.learningcontent.application.videolesson.view.LessonCueView;
import io.trellis.learningcontent.application.videolesson.view.LessonDraftView;
import io.trellis.learningcontent.application.videolesson.view.LessonWordView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCurrentView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonFiguresView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentFigures;
import io.trellis.learningcontent.domain.videolesson.policy.LessonOverview;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class VideoLessonMapper {
  private VideoLessonMapper() {}

  public static VideoLessonCardView toVideoLessonCardView(
      final LessonOverview overview, final Map<Long, ClassHead> heads) {
    final VideoLesson lesson = overview.lesson();
    final VideoAssignment current = overview.current();
    return new VideoLessonCardView(
        String.valueOf(lesson.id()),
        lesson.videoId(),
        lesson.title(),
        lesson.channelName(),
        lesson.language(),
        lesson.durationSeconds(),
        lesson.keySentenceCount(),
        lesson.wordCount(),
        overview.status(),
        lesson.hasDraft(),
        lesson.embedRefused(),
        current == null
            ? null
            : new VideoLessonCurrentView(
                String.valueOf(current.id()),
                VideoAssignmentMapper.toAssignmentClassViews(current, heads),
                current.opensAt(),
                current.dueAt()),
        overview.figures().overdue(),
        new VideoLessonFiguresView(
            overview.assignments(),
            overview.figures().students(),
            overview.figures().completed(),
            overview.figures().completionRate()));
  }

  public static HomeLesson toHomeLesson(
      final VideoLesson lesson,
      final List<VideoAssignment> assignments,
      final Map<Long, ClassHead> heads,
      final Instant dueAt,
      final AssignmentFigures figures) {
    return new HomeLesson(
        String.valueOf(lesson.id()),
        lesson.title(),
        assignments.stream()
            .flatMap(assignment -> assignment.classIds().stream())
            .distinct()
            .map(heads::get)
            .filter(Objects::nonNull)
            .map(ClassHead::name)
            .sorted()
            .toList(),
        dueAt,
        figures.completed(),
        figures.students(),
        figures.overdue());
  }

  public static VideoLessonView toVideoLessonView(
      final VideoLesson lesson, final LessonContent saved, final LessonContent draft) {
    return new VideoLessonView(
        String.valueOf(lesson.id()),
        lesson.latestRevision(),
        toLessonContentView(saved),
        toLessonContentView(draft),
        lesson.draftSavedAt(),
        lesson.embedRefused(),
        lesson.createdAt(),
        lesson.updatedAt(),
        lesson.version());
  }

  public static LessonDraftView toLessonDraftView(final VideoLesson lesson) {
    return new LessonDraftView(lesson.version(), lesson.draftSavedAt());
  }

  public static LessonContentView toLessonContentView(final LessonContent content) {
    if (content == null) {
      return null;
    }
    return new LessonContentView(
        content.videoId(),
        content.title(),
        content.channelName(),
        content.durationSeconds(),
        content.language(),
        content.transcriptId(),
        content.cues().stream().map(VideoLessonMapper::toLessonCueView).toList(),
        content.keyCueIndexes(),
        content.words().stream().map(VideoLessonMapper::toLessonWordView).toList(),
        content.convertedFrom(),
        content.readingStyle());
  }

  private static LessonCueView toLessonCueView(final LessonCue cue) {
    return new LessonCueView(
        cue.startMs(),
        cue.endMs(),
        cue.text(),
        cue.translation(),
        cue.readingPieces().stream().map(TranscriptReadingMapper::toReadingPieceView).toList(),
        cue.flag());
  }

  private static LessonWordView toLessonWordView(final LessonWord word) {
    return new LessonWordView(word.id(), word.word(), word.meaning(), word.cueIndex());
  }
}
