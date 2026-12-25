package io.trellis.assessment.domain.selfstudy.model;

/**
 * One question of a practice set. The content is the browser's canonical form of the question; the
 * id stays with it for as long as the content stays the same.
 */
public record PracticeQuestion(String id, String content) {}
