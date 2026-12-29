package io.trellis.identity.infrastructure.persistence.feedback;

import io.trellis.identity.application.view.AdminFeedback;
import io.trellis.identity.domain.feedback.FeedbackState;
import io.trellis.identity.domain.feedback.NewFeedback;

final class FeedbackEntityMapper {
  private FeedbackEntityMapper() {}

  static FeedbackEntity toFeedbackEntity(final NewFeedback feedback) {
    final FeedbackEntity entity = new FeedbackEntity();
    entity.setUserId(feedback.userId());
    entity.setKind(feedback.kind());
    entity.setMessage(feedback.message());
    entity.setPagePath(feedback.pagePath());
    entity.setUiLanguage(feedback.uiLanguage());
    entity.setState(FeedbackState.NEW);
    entity.setVersion(1);
    entity.setCreatedAt(feedback.createdAt());
    entity.setUpdatedAt(feedback.createdAt());
    return entity;
  }

  static AdminFeedback toAdminFeedback(
      final FeedbackEntity entity, final String senderName, final String senderEmail) {
    return new AdminFeedback(
        entity.getId(),
        entity.getKind(),
        entity.getState(),
        entity.getMessage(),
        entity.getPagePath(),
        entity.getUiLanguage(),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getUserId(),
        senderName,
        senderEmail);
  }
}
