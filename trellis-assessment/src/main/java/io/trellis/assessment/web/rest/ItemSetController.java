package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.error.AssessmentErrorCode;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.usecase.authoring.AddItemUseCase;
import io.trellis.assessment.application.usecase.authoring.CreateItemSetUseCase;
import io.trellis.assessment.application.usecase.authoring.DeleteItemSetUseCase;
import io.trellis.assessment.application.usecase.authoring.DeleteItemUseCase;
import io.trellis.assessment.application.usecase.authoring.ReorderItemsUseCase;
import io.trellis.assessment.application.usecase.authoring.UpdateItemSetUseCase;
import io.trellis.assessment.application.usecase.authoring.UpdateItemUseCase;
import io.trellis.assessment.application.usecase.reading.GetItemSetUseCase;
import io.trellis.assessment.application.usecase.reading.ListMyItemSetsUseCase;
import io.trellis.assessment.application.usecase.reading.MyItemSetsPageRequest;
import io.trellis.assessment.application.view.ItemSetView;
import io.trellis.assessment.application.view.ItemSetWithItemsView;
import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemSetRequest;
import io.trellis.assessment.web.rest.dto.authoring.ReorderItemsRequest;
import io.trellis.assessment.web.rest.dto.reading.ItemSetPage;
import io.trellis.assessment.web.rest.mapper.ItemSetResponseMapper;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST for the item sets of their owner (decision T12). Every response that carries a set or an
 * item carries its version as {@code ETag}; every change requires it back in {@code If-Match}, and
 * a create or add takes an optional {@code Idempotency-Key}. Errors are RFC 7807 problems from the
 * platform: this class throws nothing and builds no error body.
 */
@RestController
@RequestMapping("/api/item-sets")
@RequiredArgsConstructor
class ItemSetController {
  private static final String ITEMS = "/items";

  private final CreateItemSetUseCase createItemSet;
  private final UpdateItemSetUseCase updateItemSet;
  private final DeleteItemSetUseCase deleteItemSet;
  private final GetItemSetUseCase getItemSet;
  private final ListMyItemSetsUseCase listItemSets;
  private final AddItemUseCase addItem;
  private final UpdateItemUseCase updateItem;
  private final DeleteItemUseCase deleteItem;
  private final ReorderItemsUseCase reorderItems;

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<ItemSetView> createItemSet(
      RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          String idempotencyKey,
      @Valid @RequestBody ItemSetRequest request) {
    final ItemSetView created = createItemSet.execute(ctx, request.toDetails(), idempotencyKey);
    return ResponseEntity.created(URI.create("/api/item-sets/" + created.id()))
        .eTag(VersionETags.of(created.version()))
        .body(created);
  }

  @GetMapping
  public ItemSetPage listItemSets(
      RequestContext ctx,
      @RequestParam(defaultValue = "" + MyItemSetsPageRequest.DEFAULT_FIRST) int first,
      @RequestParam(required = false) String after) {
    return ItemSetResponseMapper.toItemSetPage(
        listItemSets.execute(ctx, new MyItemSetsPageRequest(first, after)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ItemSetWithItemsView> getItemSet(
      RequestContext ctx, @PathVariable String id) {
    return withETag(getItemSet.execute(ctx, id));
  }

  @PutMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<ItemSetView> updateItemSet(
      RequestContext ctx,
      @PathVariable String id,
      @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch,
      @Valid @RequestBody ItemSetRequest request) {
    final ItemSetView updated =
        updateItemSet.execute(ctx, id, expectedVersion(ifMatch), request.toDetails());
    return ResponseEntity.ok().eTag(VersionETags.of(updated.version())).body(updated);
  }

  @DeleteMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<Void> deleteItemSet(
      RequestContext ctx,
      @PathVariable String id,
      @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch) {
    deleteItemSet.execute(ctx, id, expectedVersion(ifMatch));
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}" + ITEMS)
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<ItemWithAnswerKeyView> addItem(
      RequestContext ctx,
      @PathVariable String id,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          String idempotencyKey,
      @Valid @RequestBody ItemRequest request) {
    final ItemWithAnswerKeyView added = addItem.execute(ctx, id, request.toInput(), idempotencyKey);
    return ResponseEntity.created(
            URI.create("/api/item-sets/" + id + ITEMS + "/" + added.item().id()))
        .eTag(VersionETags.of(added.item().version()))
        .body(added);
  }

  @PutMapping("/{id}" + ITEMS + "/{itemId}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<ItemWithAnswerKeyView> updateItem(
      RequestContext ctx,
      @PathVariable String id,
      @PathVariable String itemId,
      @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch,
      @Valid @RequestBody ItemRequest request) {
    final ItemWithAnswerKeyView updated =
        updateItem.execute(ctx, id, itemId, expectedVersion(ifMatch), request.toInput());
    return ResponseEntity.ok().eTag(VersionETags.of(updated.item().version())).body(updated);
  }

  @DeleteMapping("/{id}" + ITEMS + "/{itemId}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<Void> deleteItem(
      RequestContext ctx,
      @PathVariable String id,
      @PathVariable String itemId,
      @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch) {
    deleteItem.execute(ctx, id, itemId, expectedVersion(ifMatch));
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/{id}/item-order")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<ItemSetWithItemsView> reorderItems(
      RequestContext ctx,
      @PathVariable String id,
      @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch,
      @Valid @RequestBody ReorderItemsRequest request) {
    return withETag(reorderItems.execute(ctx, id, expectedVersion(ifMatch), request.itemIds()));
  }

  private static long expectedVersion(final String ifMatch) {
    return VersionETags.parse(ifMatch, AssessmentErrorCode.ITEM_SET_INVALID_PRECONDITION);
  }

  private static ResponseEntity<ItemSetWithItemsView> withETag(final ItemSetWithItemsView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.itemSet().version())).body(view);
  }
}
