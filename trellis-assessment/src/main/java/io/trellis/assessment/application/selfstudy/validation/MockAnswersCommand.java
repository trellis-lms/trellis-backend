package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import java.util.List;

/** The whole of the answers sent, checked against the questions the exam holds. */
public record MockAnswersCommand(List<MockQuestion> questions, List<MockAnswer> answers) {}
