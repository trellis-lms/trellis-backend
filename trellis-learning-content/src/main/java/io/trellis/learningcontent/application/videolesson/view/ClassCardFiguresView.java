package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.RetentionBucket;
import jakarta.validation.constraints.NotNull;

/**
 * Counts over a whole class, never anything about one student. Every figure is null when {@code
 * groupTooSmall}.
 *
 * @param minimumStudents how many students a figure needs
 * @param students students holding a card of a lesson given to the class
 * @param cardsDue cards waiting for review now
 * @param activeStudents students who reviewed such a card in the last 7 days
 * @param retention null also when too few students reviewed in the last 30 days
 */
public record ClassCardFiguresView(
    @NotNull boolean groupTooSmall,
    @NotNull int minimumStudents,
    Integer students,
    Integer cardsDue,
    Integer activeStudents,
    RetentionBucket retention) {}
