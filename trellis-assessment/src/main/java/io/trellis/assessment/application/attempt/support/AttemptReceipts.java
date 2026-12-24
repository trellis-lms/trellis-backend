package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AttemptReceipts {
  private final AttemptRepository attemptRepository;

  public AttemptReceiptView receiptOf(final ExamAttempt attempt) {
    return new AttemptReceiptView(
        attempt.id().toString(),
        attempt.handedInAt(),
        attempt.handInKind(),
        (int)
            attemptRepository.answersOf(attempt.id()).stream()
                .filter(answer -> answer.response().answered())
                .count());
  }
}
