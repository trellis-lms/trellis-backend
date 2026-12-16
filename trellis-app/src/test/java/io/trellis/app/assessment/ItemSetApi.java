package io.trellis.app.assessment;

import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.view.ItemSetView;
import io.trellis.assessment.application.view.ItemSetWithItemsView;
import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemSetRequest;
import io.trellis.assessment.web.rest.dto.authoring.ReorderItemsRequest;
import io.trellis.platform.web.rest.VersionETags;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.json.JsonMapper;

@RequiredArgsConstructor
class ItemSetApi {
  private static final String ITEM_SETS = "/api/item-sets";
  private static final String ITEMS = "/items";

  private final TestApiClient http;
  private final JsonMapper json;

  HttpResponse<String> create(final int port, final String bearer, final ItemSetRequest body)
      throws Exception {
    return http.request(port, HttpMethod.POST.name(), ITEM_SETS, bearer, body);
  }

  HttpResponse<String> get(final int port, final String bearer, final String id) throws Exception {
    return http.request(port, HttpMethod.GET.name(), ITEM_SETS + "/" + id, bearer, null);
  }

  HttpResponse<String> list(final int port, final String bearer, final String query)
      throws Exception {
    return http.request(port, HttpMethod.GET.name(), ITEM_SETS + query, bearer, null);
  }

  HttpResponse<String> update(
      final int port,
      final String bearer,
      final String id,
      final long version,
      final ItemSetRequest body)
      throws Exception {
    return http.request(
        port, HttpMethod.PUT.name(), ITEM_SETS + "/" + id, bearer, body, ifMatch(version));
  }

  HttpResponse<String> delete(
      final int port, final String bearer, final String id, final long version) throws Exception {
    return http.request(
        port, HttpMethod.DELETE.name(), ITEM_SETS + "/" + id, bearer, null, ifMatch(version));
  }

  HttpResponse<String> addItem(
      final int port, final String bearer, final String id, final ItemRequest body)
      throws Exception {
    return http.request(port, HttpMethod.POST.name(), ITEM_SETS + "/" + id + ITEMS, bearer, body);
  }

  HttpResponse<String> updateItem(
      final int port,
      final String bearer,
      final String id,
      final String itemId,
      final long version,
      final ItemRequest body)
      throws Exception {
    return http.request(
        port,
        HttpMethod.PUT.name(),
        ITEM_SETS + "/" + id + ITEMS + "/" + itemId,
        bearer,
        body,
        ifMatch(version));
  }

  HttpResponse<String> deleteItem(
      final int port, final String bearer, final String id, final String itemId, final long version)
      throws Exception {
    return http.request(
        port,
        HttpMethod.DELETE.name(),
        ITEM_SETS + "/" + id + ITEMS + "/" + itemId,
        bearer,
        null,
        ifMatch(version));
  }

  HttpResponse<String> reorder(
      final int port,
      final String bearer,
      final String id,
      final long version,
      final List<String> itemIds)
      throws Exception {
    return http.request(
        port,
        HttpMethod.PUT.name(),
        ITEM_SETS + "/" + id + "/item-order",
        bearer,
        new ReorderItemsRequest(itemIds),
        ifMatch(version));
  }

  ItemSetView itemSet(final HttpResponse<String> response) {
    return json.readValue(response.body(), ItemSetView.class);
  }

  ItemSetWithItemsView detail(final HttpResponse<String> response) {
    return json.readValue(response.body(), ItemSetWithItemsView.class);
  }

  ItemWithAnswerKeyView item(final HttpResponse<String> response) {
    return json.readValue(response.body(), ItemWithAnswerKeyView.class);
  }

  private static Map<String, String> ifMatch(final long version) {
    val etag = VersionETags.of(version);
    return Map.of(HttpHeaders.IF_MATCH, etag);
  }
}
