package io.trellis.assessment.application.bank.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.mapper.QuestionBankMapper;
import io.trellis.assessment.application.bank.port.QuestionBankRepository;
import io.trellis.assessment.application.bank.view.QuestionBankView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every bank the caller owns, with how many questions each holds. */
@Service
@RequiredArgsConstructor
public class ListQuestionBanksUseCase {

  private final QuestionBankRepository bankRepository;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question-bank.list")
  public List<QuestionBankView> execute(final RequestContext ctx) {
    final Long ownerId = Caller.ownerId(ctx);
    final Map<Long, Long> counts = bankRepository.countQuestionsByBank(ownerId);
    return bankRepository.findAllOwnedBy(ownerId).stream()
        .map(
            bank -> QuestionBankMapper.toQuestionBankView(bank, counts.getOrDefault(bank.id(), 0L)))
        .toList();
  }
}
