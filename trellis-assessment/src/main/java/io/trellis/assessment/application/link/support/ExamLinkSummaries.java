package io.trellis.assessment.application.link.support;

import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.ExamLinkViewer;
import io.trellis.assessment.application.link.mapper.LinkMapper;
import io.trellis.assessment.application.link.view.ExamLinkView;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** What is behind a link, for whoever opens it. */
@Service
@RequiredArgsConstructor
public class ExamLinkSummaries {
  private static final String UNKNOWN_NAME = "";

  private final RoundQueries roundQueries;
  private final UserDisplayNames displayNames;
  private final RoundClock clock;

  /**
   * @param assignment a seated viewer's own line, else null
   * @param guestName a seated guest's name, else null
   */
  public ExamLinkView of(
      final ExamRound round,
      final ExamLinkViewer viewer,
      final AssignmentItem assignment,
      final String guestName) {
    return LinkMapper.toExamLinkView(
        round,
        viewer,
        displayNames.namesOf(List.of(round.ownerId())).getOrDefault(round.ownerId(), UNKNOWN_NAME),
        roundQueries.examsOf(List.of(round.id())).get(round.id()).questionCount(),
        assignment,
        guestName,
        clock.now());
  }
}
