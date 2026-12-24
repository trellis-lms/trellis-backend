package io.trellis.learningcontent.application.videolesson.mapper;

import io.trellis.learningcontent.application.video.mapper.TranscriptReadingMapper;
import io.trellis.learningcontent.application.videolesson.view.LessonContentView;
import io.trellis.learningcontent.application.videolesson.view.LessonCueView;
import io.trellis.learningcontent.application.videolesson.view.LessonDraftView;
import io.trellis.learningcontent.application.videolesson.view.LessonWordView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonView;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;

public final class VideoLessonMapper {
  private VideoLessonMapper() {}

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
