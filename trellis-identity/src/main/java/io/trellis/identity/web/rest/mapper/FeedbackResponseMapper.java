package io.trellis.identity.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.identity.application.view.AdminFeedback;
import io.trellis.identity.application.view.FeedbackReceipt;
import io.trellis.identity.web.rest.dto.feedback.AdminFeedbackPage;
import io.trellis.identity.web.rest.dto.feedback.AdminFeedbackView;
import io.trellis.identity.web.rest.dto.feedback.FeedbackReceiptView;
import io.trellis.identity.web.rest.dto.feedback.FeedbackSenderView;

public final class FeedbackResponseMapper {
  private FeedbackResponseMapper() {}

  public static FeedbackReceiptView toFeedbackReceiptView(final FeedbackReceipt receipt) {
    return new FeedbackReceiptView(receipt.id().toString(), receipt.createdAt());
  }

  public static AdminFeedbackView toAdminFeedbackView(final AdminFeedback feedback) {
    final FeedbackSenderView sender =
        new FeedbackSenderView(
            feedback.senderId().toString(), feedback.senderName(), feedback.senderEmail());
    return new AdminFeedbackView(
        feedback.id().toString(),
        feedback.kind(),
        feedback.state(),
        feedback.message(),
        feedback.pagePath(),
        feedback.uiLanguage(),
        feedback.version(),
        feedback.createdAt(),
        feedback.updatedAt(),
        sender);
  }

  public static AdminFeedbackPage toAdminFeedbackPage(final CursorPage<AdminFeedback> page) {
    final CursorPage<AdminFeedbackView> views =
        page.map(FeedbackResponseMapper::toAdminFeedbackView);
    return new AdminFeedbackPage(views.items(), views.nextCursor(), views.hasNext());
  }
}
