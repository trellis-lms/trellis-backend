package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One topic the learner has words in.
 *
 * @param known words with an interval of 21 days or more
 * @param latestAt when its newest word was saved
 * @param today what a session of this topic would ask today, within today's limits
 */
public record TopicView(
    @NotNull WordTopic topic,
    @NotNull int count,
    @NotNull int known,
    @NotNull Instant latestAt,
    @NotNull List<String> languages,
    @NotNull int today) {}
