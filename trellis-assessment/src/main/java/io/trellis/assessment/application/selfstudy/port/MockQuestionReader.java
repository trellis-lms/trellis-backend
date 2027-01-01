package io.trellis.assessment.application.selfstudy.port;

import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;

/** Reads the browser's canonical form of a saved question into its parts and key. */
public interface MockQuestionReader {

  MockQuestion read(PracticeQuestion question);
}
