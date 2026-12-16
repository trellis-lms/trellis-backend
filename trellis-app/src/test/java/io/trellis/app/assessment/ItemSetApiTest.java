package io.trellis.app.assessment;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.api.dto.ItemType;
import io.trellis.assessment.application.view.ItemSetWithItemsView;
import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest.ChoiceOptionRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemSetRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@Import(ItemSetApi.class)
@RequiredArgsConstructor
class ItemSetApiTest {
  private static final String LEARNER_ROLE = "learner";
  private static final String VIOLATIONS = "errors";

  @LocalServerPort private int port;

  private final ItemSetApi api;
  private final TestApiClient http;
  private final JsonMapper json;

  @Test
  void ownerCreatesASetAddsItemsOfEveryTypeAndReadsThemBackWithTheirKeys() throws Exception {
    // Given
    val owner = learner();
    val set =
        api.itemSet(api.create(port, owner, new ItemSetRequest("Daily words", "Basics", "en")));

    // When
    for (val item : ItemSamples.allTypes()) {
      assertEquals(
          HttpStatus.CREATED.value(), api.addItem(port, owner, set.id(), item).statusCode());
    }
    val reloaded = api.detail(api.get(port, owner, set.id()));

    // Then
    assertEquals("Daily words", reloaded.itemSet().title());
    assertEquals("Basics", reloaded.itemSet().description());
    assertEquals("en", reloaded.itemSet().tag());
    assertEquals(
        List.of(
            ItemType.SINGLE_CHOICE,
            ItemType.MULTIPLE_CHOICE,
            ItemType.TRUE_FALSE,
            ItemType.SHORT_ANSWER,
            ItemType.CLOZE,
            ItemType.PAIR),
        reloaded.items().stream().map(item -> item.item().type()).toList());
    assertEquals(List.of(1, 2, 3, 4, 5, 6), positions(reloaded));

    val single = reloaded.items().get(0);
    assertEquals(
        List.of("a", "b"), single.item().content().options().stream().map(o -> o.id()).toList());
    assertEquals(List.of("a"), single.answerKey().correctOptionIds());
    assertEquals("An apple grows on a tree.", single.explanation());
    assertEquals(ItemSamples.VIDEO_ID, single.item().mediaAnchor().videoId());
    assertEquals(1_000L, single.item().mediaAnchor().startMs());
    assertEquals(5_000L, single.item().mediaAnchor().endMs());

    assertEquals(List.of("a", "c"), reloaded.items().get(1).answerKey().correctOptionIds());
    assertTrue(reloaded.items().get(2).answerKey().statementIsTrue());
    assertEquals(
        List.of("Hello", "Hi there"), reloaded.items().get(3).answerKey().acceptedAnswers());
    assertNull(reloaded.items().get(3).item().mediaAnchor());
    assertEquals(
        "I {{b1}} to {{b2}} every day.", reloaded.items().get(4).item().content().clozeText());
    assertEquals(
        List.of("go", "walk"),
        reloaded.items().get(4).answerKey().blanks().get(0).acceptedAnswers());
    assertEquals(2, reloaded.items().get(5).item().content().leftEntries().size());
    assertEquals("r2", reloaded.items().get(5).answerKey().matches().get(0).rightEntryId());
  }

  @Test
  void anItemKeepsItsIdWhenItsNeighboursChange() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Stable ids", null, null)));
    val first = api.item(api.addItem(port, owner, set.id(), ItemSamples.trueFalse()));
    val second = api.item(api.addItem(port, owner, set.id(), ItemSamples.shortAnswer()));

    // When
    api.deleteItem(port, owner, set.id(), first.item().id(), first.item().version());
    val third = api.item(api.addItem(port, owner, set.id(), ItemSamples.cloze()));
    val reloaded = api.detail(api.get(port, owner, set.id()));

    // Then
    assertEquals(
        List.of(second.item().id(), third.item().id()),
        reloaded.items().stream().map(item -> item.item().id()).toList());
  }

  @Test
  void aMissingCorrectAnswerIsRejectedWithTheFieldThatIsMissing() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Keys", null, null)));
    val withoutKey =
        new ItemRequest(
            ItemType.SINGLE_CHOICE,
            "Pick one",
            null,
            null,
            List.of(new ChoiceOptionRequest("a", "One"), new ChoiceOptionRequest("b", "Two")),
            List.of(),
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // When
    val response = api.addItem(port, owner, set.id(), withoutKey);

    // Then
    val body = http.assertJsonBody(response, HttpStatus.BAD_REQUEST.value());
    assertTrue(violationFields(body).contains("correctOptionIds"));
    assertTrue(api.detail(api.get(port, owner, set.id())).items().isEmpty());
  }

  @Test
  void duplicateOptionIdsAreRejectedWithTheFieldThatRepeats() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Options", null, null)));
    val repeated =
        new ItemRequest(
            ItemType.MULTIPLE_CHOICE,
            "Pick some",
            null,
            null,
            List.of(new ChoiceOptionRequest("a", "One"), new ChoiceOptionRequest("a", "Two")),
            List.of("a"),
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // When
    val response = api.addItem(port, owner, set.id(), repeated);

    // Then
    val body = http.assertJsonBody(response, HttpStatus.BAD_REQUEST.value());
    assertTrue(violationFields(body).contains("options[1].id"));
  }

  @Test
  void aStaleVersionIsRefusedAndTheNewerWriteSurvives() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("First title", null, null)));
    val item = api.item(api.addItem(port, owner, set.id(), ItemSamples.trueFalse()));
    val setAfterItem = api.detail(api.get(port, owner, set.id())).itemSet();
    api.update(
        port,
        owner,
        set.id(),
        setAfterItem.version(),
        new ItemSetRequest("Second title", null, null));
    api.updateItem(
        port, owner, set.id(), item.item().id(), item.item().version(), ItemSamples.shortAnswer());

    // When
    val staleSet =
        api.update(
            port, owner, set.id(), setAfterItem.version(), new ItemSetRequest("Lost", null, null));
    val staleItem =
        api.updateItem(
            port, owner, set.id(), item.item().id(), item.item().version(), ItemSamples.cloze());

    // Then
    assertEquals(HttpStatus.PRECONDITION_FAILED.value(), staleSet.statusCode());
    assertEquals(HttpStatus.PRECONDITION_FAILED.value(), staleItem.statusCode());
    val reloaded = api.detail(api.get(port, owner, set.id()));
    assertEquals("Second title", reloaded.itemSet().title());
    assertEquals(ItemType.SHORT_ANSWER, reloaded.items().getFirst().item().type());
  }

  @Test
  void anotherUserGetsNotFoundOnEveryReadAndWrite() throws Exception {
    // Given
    val owner = learner();
    val stranger = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Private", null, null)));
    val item = api.item(api.addItem(port, owner, set.id(), ItemSamples.trueFalse()));

    // When
    val responses =
        List.of(
            api.get(port, stranger, set.id()),
            api.update(
                port, stranger, set.id(), set.version(), new ItemSetRequest("Taken", null, null)),
            api.delete(port, stranger, set.id(), set.version()),
            api.addItem(port, stranger, set.id(), ItemSamples.trueFalse()),
            api.updateItem(
                port,
                stranger,
                set.id(),
                item.item().id(),
                item.item().version(),
                ItemSamples.trueFalse()),
            api.deleteItem(port, stranger, set.id(), item.item().id(), item.item().version()),
            api.reorder(port, stranger, set.id(), set.version(), List.of(item.item().id())));

    // Then
    for (val response : responses) {
      assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
    }
    val reloaded = api.detail(api.get(port, owner, set.id()));
    assertEquals("Private", reloaded.itemSet().title());
    assertEquals(1, reloaded.items().size());
  }

  @Test
  void reorderPersistsTheNewOrder() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Order", null, null)));
    val ids = new ArrayList<String>();
    for (val item :
        List.of(ItemSamples.trueFalse(), ItemSamples.shortAnswer(), ItemSamples.cloze())) {
      ids.add(api.item(api.addItem(port, owner, set.id(), item)).item().id());
    }
    val before = api.detail(api.get(port, owner, set.id())).itemSet();
    val reversed = List.of(ids.get(2), ids.get(0), ids.get(1));

    // When
    val response = api.reorder(port, owner, set.id(), before.version(), reversed);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    val reloaded = api.detail(api.get(port, owner, set.id()));
    assertEquals(reversed, reloaded.items().stream().map(item -> item.item().id()).toList());
    assertEquals(List.of(1, 2, 3), positions(reloaded));
    assertTrue(reloaded.itemSet().version() > before.version());
  }

  @Test
  void reorderThatLeavesAnItemOutIsRejected() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Short list", null, null)));
    val first = api.item(api.addItem(port, owner, set.id(), ItemSamples.trueFalse()));
    api.addItem(port, owner, set.id(), ItemSamples.shortAnswer());
    val before = api.detail(api.get(port, owner, set.id()));

    // When
    val response =
        api.reorder(port, owner, set.id(), before.itemSet().version(), List.of(first.item().id()));

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode());
    assertEquals(
        before.items().stream().map(item -> item.item().id()).toList(),
        api.detail(api.get(port, owner, set.id())).items().stream()
            .map(item -> item.item().id())
            .toList());
  }

  @Test
  void listShowsOnlyMyItemSetsNewestFirstInPages() throws Exception {
    // Given
    val owner = learner();
    val other = learner();
    api.create(port, owner, new ItemSetRequest("Oldest", null, null));
    api.create(port, owner, new ItemSetRequest("Newest", null, null));
    api.create(port, other, new ItemSetRequest("Not mine", null, null));

    // When
    val firstPage = http.assertJsonBody(api.list(port, owner, "?first=1"), HttpStatus.OK.value());
    val cursor = firstPage.path("nextCursor").asString();
    val secondPage =
        http.assertJsonBody(
            api.list(
                port,
                owner,
                "?first=1&after="
                    + java.net.URLEncoder.encode(cursor, java.nio.charset.StandardCharsets.UTF_8)),
            HttpStatus.OK.value());

    // Then
    assertEquals("Newest", firstPage.path("items").path(0).path("title").asString());
    assertTrue(firstPage.path("hasNext").asBoolean());
    assertEquals("Oldest", secondPage.path("items").path(0).path("title").asString());
    assertFalse(secondPage.path("hasNext").asBoolean());
  }

  @Test
  void deletingASetRemovesItAndItsItems() throws Exception {
    // Given
    val owner = learner();
    val set = api.itemSet(api.create(port, owner, new ItemSetRequest("Short lived", null, null)));
    api.addItem(port, owner, set.id(), ItemSamples.trueFalse());
    val current = api.detail(api.get(port, owner, set.id())).itemSet();

    // When
    val response = api.delete(port, owner, set.id(), current.version());

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode());
    assertEquals(HttpStatus.NOT_FOUND.value(), api.get(port, owner, set.id()).statusCode());
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), LEARNER_ROLE);
  }

  private static List<Integer> positions(final ItemSetWithItemsView view) {
    return view.items().stream()
        .map(ItemWithAnswerKeyView::item)
        .map(item -> item.position())
        .toList();
  }

  private static List<String> violationFields(final JsonNode body) {
    return body.path(VIOLATIONS).valueStream().map(v -> v.path("field").asString()).toList();
  }
}
