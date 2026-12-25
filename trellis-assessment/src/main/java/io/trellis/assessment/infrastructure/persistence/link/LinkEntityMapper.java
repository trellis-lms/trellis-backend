package io.trellis.assessment.infrastructure.persistence.link;

import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.common.id.ShortCode;

final class LinkEntityMapper {
  private LinkEntityMapper() {}

  static ExamRoundLink toLink(final ExamRoundLinkEntity row) {
    return new ExamRoundLink(
        row.getId(), row.getRoundId(), new ShortCode(row.getCode()), row.isEnabled());
  }
}
