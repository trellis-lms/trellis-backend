package io.trellis.assessment.application.bank.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.bank.port.QuestionBankRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.bank.model.QuestionBank;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Which bank of the caller something goes in. */
@Service
@RequiredArgsConstructor
public class QuestionBanks {

  private final QuestionBankRepository bankRepository;
  private final Clock clock;

  public QuestionBank requireOwned(final RequestContext ctx, final String id) {
    final Long ownerId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(bankRepository::findById)
        .filter(bank -> bank.ownerId().equals(ownerId))
        .orElseThrow(() -> AssessmentErrors.bankNotFound(id));
  }

  /**
   * The bank new content is filed in: the one named, which must accept content, or else the
   * caller's default bank, made now if they have none.
   */
  public QuestionBank forNewContent(final RequestContext ctx, final String bankId) {
    if (bankId != null) {
      final QuestionBank named = requireOwned(ctx, bankId);
      if (named.isArchived()) {
        throw AssessmentErrors.bankArchived(bankId);
      }
      return named;
    }

    final Long ownerId = Caller.ownerId(ctx);
    return bankRepository
        .findFallback(ownerId)
        .orElseGet(
            () -> {
              bankRepository.createDefaultIfAbsent(
                  ownerId, QuestionBank.DEFAULT_NAME, clock.instant());
              return bankRepository
                  .findFallback(ownerId)
                  .orElseThrow(
                      () -> new IllegalStateException(AssessmentMessages.DEFAULT_BANK_MISSING));
            });
  }
}
