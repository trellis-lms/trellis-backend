package io.trellis.learningcontent.application.review.port;

/**
 * What the learner has answered in one study day, undone answers left out.
 *
 * @param newDone first answers of new cards
 * @param newSentencesDone the same, of sentence cards only
 * @param reviewsDone answers of cards in review
 */
public record DayCounts(int newDone, int newSentencesDone, int reviewsDone) {}
