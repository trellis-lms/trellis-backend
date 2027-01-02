package io.trellis.learningcontent.infrastructure.security;

import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class VideoRateLimitConfiguration {
  private static final String SUBJECT_ACTOR = "actor";

  @Value("${trellis.rate-limit.policies.video-transcript-request:10/PT1M}")
  private String request;

  @Value("${trellis.rate-limit.policies.video-transcript-translation:20/PT1M}")
  private String translate;

  @Value("${trellis.rate-limit.policies.video-transcript-translation-request:10/PT1M}")
  private String translationRequest;

  @Value("${trellis.rate-limit.policies.video-transcript-readings-request:10/PT1M}")
  private String readingsRequest;

  @Value("${trellis.rate-limit.policies.video-practice-answer:60/PT1M}")
  private String practiceAnswer;

  @Value("${trellis.rate-limit.policies.video-library-write:60/PT1M}")
  private String libraryWrite;

  @Value("${trellis.rate-limit.policies.video-library-position:60/PT1M}")
  private String position;

  @Value("${trellis.rate-limit.policies.video-library-import:5/PT1M}")
  private String libraryImport;

  @Value("${trellis.rate-limit.policies.video-lesson-write:120/PT1M}")
  private String lessonWrite;

  @Value("${trellis.rate-limit.policies.video-assignment-progress:120/PT1M}")
  private String assignmentProgress;

  @Value("${trellis.rate-limit.policies.video-assignment-reminder:10/PT1M}")
  private String assignmentReminder;

  @Value("${trellis.rate-limit.policies.video-caption-admin:30/PT1M}")
  private String captionAdmin;

  @Value("${trellis.rate-limit.policies.video-translation-admin:30/PT1M}")
  private String translationAdmin;

  @Value("${trellis.rate-limit.policies.video-translation-test:5/PT1M}")
  private String translationTest;

  @Value("${trellis.rate-limit.policies.video-word-meaning:30/PT1M,300/PT1H}")
  private String wordMeaning;

  @Bean
  RateLimitPolicy videoWordMeaningPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.WORD_MEANING, SUBJECT_ACTOR, value -> value, wordMeaning);
  }

  @Bean
  RateLimitPolicy videoTranslationAdminPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.TRANSLATION_ADMIN, SUBJECT_ACTOR, value -> value, translationAdmin);
  }

  @Bean
  RateLimitPolicy videoTranslationTestPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.TRANSLATION_TEST, SUBJECT_ACTOR, value -> value, translationTest);
  }

  @Value("${trellis.rate-limit.policies.video-public-moderation:30/PT1M}")
  private String publicModeration;

  @Bean
  RateLimitPolicy videoPublicModerationPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.PUBLIC_MODERATION, SUBJECT_ACTOR, value -> value, publicModeration);
  }

  @Bean
  RateLimitPolicy videoAssignmentReminderPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.ASSIGNMENT_REMINDER,
        SUBJECT_ACTOR,
        value -> value,
        assignmentReminder);
  }

  @Bean
  RateLimitPolicy videoAssignmentProgressPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.ASSIGNMENT_PROGRESS,
        SUBJECT_ACTOR,
        value -> value,
        assignmentProgress);
  }

  @Bean
  RateLimitPolicy videoLessonWritePolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.LESSON_WRITE, SUBJECT_ACTOR, value -> value, lessonWrite);
  }

  @Bean
  RateLimitPolicy videoCaptionAdminPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.CAPTION_ADMIN, SUBJECT_ACTOR, value -> value, captionAdmin);
  }

  @Bean
  RateLimitPolicy videoTranscriptRequestPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.REQUEST, SUBJECT_ACTOR, value -> value, request);
  }

  @Bean
  RateLimitPolicy videoTranscriptTranslationPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.TRANSLATE, SUBJECT_ACTOR, value -> value, translate);
  }

  @Bean
  RateLimitPolicy videoTranscriptTranslationRequestPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.TRANSLATION_REQUEST,
        SUBJECT_ACTOR,
        value -> value,
        translationRequest);
  }

  @Bean
  RateLimitPolicy videoTranscriptReadingsRequestPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.READINGS_REQUEST, SUBJECT_ACTOR, value -> value, readingsRequest);
  }

  @Bean
  RateLimitPolicy videoPracticeAnswerPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.PRACTICE_ANSWER, SUBJECT_ACTOR, value -> value, practiceAnswer);
  }

  @Bean
  RateLimitPolicy videoLibraryWritePolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.LIBRARY_WRITE, SUBJECT_ACTOR, value -> value, libraryWrite);
  }

  @Bean
  RateLimitPolicy videoLibraryPositionPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.POSITION, SUBJECT_ACTOR, value -> value, position);
  }

  @Bean
  RateLimitPolicy videoLibraryImportPolicy() {
    return RateLimitPolicies.parse(
        VideoRateLimitPolicies.LIBRARY_IMPORT, SUBJECT_ACTOR, value -> value, libraryImport);
  }
}
