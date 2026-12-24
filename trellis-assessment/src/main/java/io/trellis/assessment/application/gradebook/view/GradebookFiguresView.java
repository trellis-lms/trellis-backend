package io.trellis.assessment.application.gradebook.view;

import java.math.BigDecimal;

/**
 * Figures of all rows the filters leave.
 *
 * @param handedIn rows with a handed-in paper, on time or late
 * @param waiting rows whose paper waits for marking
 * @param average out of 10 over the rows with a score, or null when none has one
 * @param highest as above
 * @param lowest as above
 */
public record GradebookFiguresView(
    long rows,
    long handedIn,
    long waiting,
    BigDecimal average,
    BigDecimal highest,
    BigDecimal lowest) {}
