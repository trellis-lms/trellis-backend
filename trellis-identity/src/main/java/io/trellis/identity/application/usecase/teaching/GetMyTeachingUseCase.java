package io.trellis.identity.application.usecase.teaching;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.support.TeachingEligibility;
import io.trellis.identity.application.view.MyTeachingView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tells the caller whether they teach or may start. */
@Service
@RequiredArgsConstructor
public class GetMyTeachingUseCase {
  private final TeachingEligibility eligibility;

  @Transactional(readOnly = true)
  public MyTeachingView execute(final RequestContext ctx) {
    return new MyTeachingView(eligibility.of(ctx));
  }
}
