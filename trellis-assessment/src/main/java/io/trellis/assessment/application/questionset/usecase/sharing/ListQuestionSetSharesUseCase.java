package io.trellis.assessment.application.questionset.usecase.sharing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.mapper.QuestionSetReadMapper;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.questionset.view.QuestionSetShareView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserContact;
import io.trellis.identity.api.UserContacts;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Who the owner shared an exam with. */
@Service
@RequiredArgsConstructor
public class ListQuestionSetSharesUseCase {

  private final QuestionSetLoader loader;
  private final QuestionSetShares shares;
  private final UserContacts contacts;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question-set.shares")
  public List<QuestionSetShareView> execute(final RequestContext ctx, final String id) {
    final List<QuestionSetShares.Share> found = shares.of(loader.requireOwned(ctx, id).id());

    // The owner typed each of these addresses themselves.
    final Map<Long, UserContact> people =
        contacts.contactsOf(found.stream().map(QuestionSetShares.Share::userId).toList());
    return found.stream()
        .map(share -> QuestionSetReadMapper.toShareView(share, people.get(share.userId())))
        .toList();
  }
}
