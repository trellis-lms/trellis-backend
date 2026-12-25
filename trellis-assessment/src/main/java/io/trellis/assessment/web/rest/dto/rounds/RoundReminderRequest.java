package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * @param studentIds who to remind; left out, everyone who can still do the round. An empty list is
 *     not the same: it names nobody and is refused
 * @param guestIds read only to refuse them: a guest is never reminded
 */
public record RoundReminderRequest(
    @Size(max = 500) List<@NotNull String> studentIds,
    @Size(max = 500) List<@NotNull String> guestIds,
    String text) {}
