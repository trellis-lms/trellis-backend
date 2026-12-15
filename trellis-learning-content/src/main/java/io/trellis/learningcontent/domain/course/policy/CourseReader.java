package io.trellis.learningcontent.domain.course.policy;

/**
 * What the visibility rule needs to know about the caller, already resolved from permissions by the
 * application layer (the domain does not know about tokens or the authorization service).
 *
 * @param userId the id of the caller's {@code users} row, for a user or a service; null for the
 *     system and anonymous actors, which own no courses
 * @param manager holds {@code course:manage}: sees every course in every status
 */
public record CourseReader(Long userId, boolean manager) {}
