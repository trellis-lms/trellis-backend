package io.trellis.assessment.domain.grading.model;

import io.trellis.assessment.domain.selfstudy.model.MockMark;
import java.util.List;

/**
 * How one answer was marked, and the key to show for it.
 *
 * @param answer the accepted text of a fill-in question or the model answer of an essay
 */
public record AnswerVerdict(MockMark mark, List<String> correctChoiceIds, String answer) {}
