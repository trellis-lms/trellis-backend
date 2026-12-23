package io.trellis.notification.web.rest.dto.inbox;

/**
 * Data of an {@code inbox-changed} event: the bell's number, never item content. The client reads
 * the items through the list, where they are authorized.
 */
public record InboxChangedSignal(int unreadCount, boolean hasMore) {}
