package io.trellis.notification.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.security.NotificationRateLimitPolicies;
import io.trellis.notification.application.inbox.usecase.marking.MarkInboxItemReadUseCase;
import io.trellis.notification.application.inbox.usecase.marking.MarkInboxReadUntilUseCase;
import io.trellis.notification.application.inbox.usecase.reading.GetUnreadCountUseCase;
import io.trellis.notification.application.inbox.usecase.reading.ListInboxItemsQuery;
import io.trellis.notification.application.inbox.usecase.reading.ListInboxItemsUseCase;
import io.trellis.notification.application.inbox.view.UnreadCountView;
import io.trellis.notification.web.rest.dto.inbox.InboxPage;
import io.trellis.notification.web.rest.dto.inbox.ReadUntilRequest;
import io.trellis.notification.web.rest.mapper.InboxResponseMapper;
import io.trellis.notification.web.rest.stream.InboxStreams;
import io.trellis.platform.security.ActorAuthentication;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** The caller's own inbox. No request names a user. */
@RestController
@RequestMapping("/api/notification-inbox")
@RequiredArgsConstructor
class InboxController {

  private final ListInboxItemsUseCase listInboxItems;
  private final GetUnreadCountUseCase getUnreadCount;
  private final MarkInboxItemReadUseCase markInboxItemRead;
  private final MarkInboxReadUntilUseCase markInboxReadUntil;
  private final InboxStreams inboxStreams;

  @GetMapping("/items")
  @RateLimited(policy = NotificationRateLimitPolicies.INBOX_READ)
  public InboxPage listInboxItems(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + ListInboxItemsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final Boolean unread,
      @RequestParam(required = false) final InboxItemKind kind) {
    return InboxResponseMapper.toInboxPage(
        listInboxItems.execute(ctx, new ListInboxItemsQuery(first, after, unread, kind)),
        ctx.requestTime());
  }

  @GetMapping("/unread-count")
  @RateLimited(policy = NotificationRateLimitPolicies.INBOX_READ)
  public UnreadCountView getUnreadCount(final RequestContext ctx) {
    return getUnreadCount.execute(ctx);
  }

  @PutMapping("/items/{itemId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markInboxItemRead(final RequestContext ctx, @PathVariable final String itemId) {
    markInboxItemRead.execute(ctx, itemId);
  }

  @PutMapping("/read-until")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markInboxReadUntil(
      final RequestContext ctx, @Valid @RequestBody final ReadUntilRequest request) {
    markInboxReadUntil.execute(ctx, request.at());
  }

  /** Server-sent {@code inbox-changed} events; see {@link InboxStreams}. */
  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  @RateLimited(policy = NotificationRateLimitPolicies.INBOX_STREAM)
  public SseEmitter streamInbox(final RequestContext ctx, final Authentication authentication) {
    return inboxStreams.open(ctx, expiryOf(authentication));
  }

  private static Optional<Instant> expiryOf(final Authentication authentication) {
    return authentication instanceof ActorAuthentication actorAuthentication
        ? actorAuthentication.expiresAt()
        : Optional.empty();
  }
}
