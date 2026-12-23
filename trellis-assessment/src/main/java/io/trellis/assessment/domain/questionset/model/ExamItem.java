package io.trellis.assessment.domain.questionset.model;

import io.trellis.assessment.domain.question.model.QuestionBody;
import java.math.BigDecimal;

/**
 * One question of an exam as it is saved: a revision to keep, a question written here, or both,
 * which edits that question.
 */
public record ExamItem(String questionRevisionId, BigDecimal points, QuestionBody question) {}
