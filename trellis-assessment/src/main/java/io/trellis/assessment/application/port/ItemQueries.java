package io.trellis.assessment.application.port;

import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import java.util.List;

/**
 * Read-only queries over {@code item_set_item} that answer straight with views. The only reader of
 * answer keys is the owner editing the set; a read for learners gets its own query returning {@code
 * ItemView} only.
 */
public interface ItemQueries {

  /** Every item of the set in order, with its answer key and explanation, in one query. */
  List<ItemWithAnswerKeyView> itemsWithAnswerKeys(Long itemSetId);
}
