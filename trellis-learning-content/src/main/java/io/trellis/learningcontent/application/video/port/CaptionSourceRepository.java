package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.time.Instant;
import java.util.List;

public interface CaptionSourceRepository {
  /** The version of the policy row. */
  long version();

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

  /** Records one save and its changes. */
  void recordChanges(List<CaptionChangeView> changes, Instant at, Long by);
}
