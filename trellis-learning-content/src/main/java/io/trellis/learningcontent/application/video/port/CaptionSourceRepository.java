package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.time.Instant;
import java.util.List;

public interface CaptionSourceRepository {
  /** The version of the policy row. */
  long version();

  /** When the policy or a key last changed. */
  Instant changedAt();

  /**
   * Locks the policy until the transaction ends. Writers take their locks in one order, so they
   * cannot deadlock: the policy row, then key rows by provider, then setting rows by source name.
   */
  void lockPolicy();

  /** New transcripts one person may ask for in a UTC day. */
  int dailyRequestsPerUser();

  void setDailyRequestsPerUser(int requests);

  /** In the order of use. */
  List<CaptionSourceView> sources();

  /**
   * Takes the next version, which also locks the policy until the transaction ends.
   *
   * @return false when someone else saved first
   */
  boolean advanceVersion(long expectedVersion, Instant at, Long by);

  /** Stores the settings in the given order. */
  void replaceSettings(List<CaptionSourceSetting> settings);

  /** Notes that something the worker depends on changed, without a new policy version. */
  void touch(Instant at, Long by);

  /**
   * Lets the source rest until {@code until}; a rest only ever extends. For a source with an
   * account it counts only while {@code keyRevision} is still the saved key.
   */
  void rest(CaptionSource source, Instant until, Long keyRevision);

  /** Ends the rests of every source read through this account, whose key has changed. */
  void clearRests(CaptionProvider provider);

  /** Records one save and its changes. */
  void recordChanges(List<CaptionChangeView> changes, Instant at, Long by);
}
