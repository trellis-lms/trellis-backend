package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** {@code lobby.changed}; {@code players} is filled for the teacher only. */
public record LiveLobbyMessage(
    @NotNull int playerCount, @NotNull int connectedCount, @NotNull List<LivePlayer> players) {}
