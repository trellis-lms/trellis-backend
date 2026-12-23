package io.trellis.notification.application.inbox.port;

import io.trellis.notification.api.dto.InboxItemKind;

/**
 * @param recipientId whose inbox; always the caller
 * @param unread only unread or only read items, or null for both
 * @param kind only this kind, or null for every kind
 */
public record InboxFilter(Long recipientId, Boolean unread, InboxItemKind kind) {}
