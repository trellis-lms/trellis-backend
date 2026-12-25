package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.UserDisplayNames;
import java.util.Collection;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The display names of a loaded room's players. */
@Service
@RequiredArgsConstructor
public class NameLivePlayersUseCase {
  private final UserDisplayNames names;

  @Transactional
  public Map<Long, String> execute(final RequestContext ctx, final Collection<Long> studentIds) {
    return names.namesOf(studentIds);
  }
}
