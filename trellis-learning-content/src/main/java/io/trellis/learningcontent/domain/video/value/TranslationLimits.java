package io.trellis.learningcontent.domain.video.value;

/**
 * What bounds the AI bill. Days are UTC days.
 *
 * @param dailyRequestsPerUser translation jobs one person may have queued a day
 * @param dailyRequestsTotal translation jobs the whole platform may queue a day
 * @param maxTranscriptChars the longest transcript that is sent to a provider
 */
public record TranslationLimits(
    int dailyRequestsPerUser, int dailyRequestsTotal, int maxTranscriptChars) {}
