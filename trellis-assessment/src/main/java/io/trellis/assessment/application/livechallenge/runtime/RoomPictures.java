package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.api.live.LivePicture;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.platform.media.api.MediaLinks;
import io.trellis.platform.media.api.MediaTokens;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * One room's picture links: one link a picture, shared by everyone, signed again only when little
 * of its life is left. Used by the room's thread alone.
 */
@Slf4j
class RoomPictures {
  private static final Duration RENEW_WHEN_LEFT = Duration.ofMinutes(2);

  private final MediaLinks mediaLinks;
  private final Duration ttl;
  private final Clock clock;
  private final Map<String, MediaLinks.Link> signed = new HashMap<>();

  RoomPictures(final MediaLinks mediaLinks, final Duration ttl, final Clock clock) {
    this.mediaLinks = mediaLinks;
    this.ttl = ttl;
    this.clock = clock;
  }

  List<LivePicture> ofPrompt(final QuestionBody body) {
    return linksTo(MediaTokens.refsIn(body.prompt()));
  }

  /** In an order of their own, so a picture's place does not tell which option it belongs to. */
  List<LivePicture> ofOptions(final QuestionBody body, final long seed) {
    final Set<String> refs =
        MediaTokens.refsIn(body.content().options().stream().map(ContentEntry::text).toList());
    final List<String> shuffled = new ArrayList<>(refs);
    Collections.shuffle(shuffled, new Random(seed));
    return linksTo(shuffled);
  }

  List<LivePicture> ofExplanation(final QuestionBody body) {
    return linksTo(MediaTokens.refsIn(body.explanation()));
  }

  private List<LivePicture> linksTo(final Collection<String> refs) {
    final Instant renewBefore = clock.instant().plus(RENEW_WHEN_LEFT);
    final List<String> wanted =
        refs.stream()
            .filter(
                ref ->
                    !signed.containsKey(ref) || signed.get(ref).expiresAt().isBefore(renewBefore))
            .toList();
    if (!wanted.isEmpty()) {
      try {
        signed.putAll(mediaLinks.linksTo(wanted, ttl));
      } catch (final RuntimeException unsigned) {
        // The question is still playable as text; the next message tries again.
        log.warn("Picture links of a live room could not be signed", unsigned);
      }
    }
    return refs.stream()
        .filter(signed::containsKey)
        .map(ref -> new LivePicture(ref, signed.get(ref).url(), signed.get(ref).expiresAt()))
        .toList();
  }
}
