package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.AssessmentModule;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaOwner;
import io.trellis.platform.media.api.MediaReferences;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The pictures a set holds on to. A picture nothing names any more is removed by the media
 * clean-up. No {@code MediaAccessPolicy} knows this owner, so only the author reads them.
 */
@Component
@RequiredArgsConstructor
public class PracticeSetPictures {
  /** {@code media_ref.owner_type} of a practice set. */
  private static final String OWNER_TYPE = "PRACTICE_SET";

  private final MediaReferences mediaReferences;

  /** Makes {@code refs} the pictures of the set; each must be a ready picture of its author. */
  public void keep(final PracticeSet set, final Set<String> refs) {
    // The field only matters to access policies, and a set has none.
    mediaReferences.replace(set.learnerId(), ownerOf(set), Map.of(MediaField.PROMPT, refs));
  }

  public void release(final PracticeSet set) {
    mediaReferences.replace(set.learnerId(), ownerOf(set), Map.of());
  }

  private static MediaOwner ownerOf(final PracticeSet set) {
    return new MediaOwner(AssessmentModule.NAME, OWNER_TYPE, set.id());
  }
}
