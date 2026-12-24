package io.trellis.platform.events.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import io.trellis.platform.events.EventHeaders;
import io.trellis.platform.events.envelope.EventEnvelope;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.val;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Contract test: what the relay puts on the wire must validate against {@code
 * contracts/events/envelope.schema.json} (with format assertions on), and the shared example must
 * round-trip through the Java record unchanged.
 */
class EnvelopeContractTest {
  private static final Path CONTRACTS = Path.of(System.getProperty("trellis.contracts.dir"));
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Test
  void relayedEnvelopeValidatesAgainstSchema() throws IOException {
    val schema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(Files.readString(CONTRACTS.resolve("events/envelope.schema.json")));
    val row =
        new PendingRow(
            1L,
            UUID.fromString("01a1d97f-e500-7d85-a591-84b62830fb11"),
            "notification.published",
            1,
            "Notification",
            "NT-7K2M-9QXA-4P8R",
            "Notification:NT-7K2M-9QXA-4P8R",
            "notification.published",
            Files.readString(CONTRACTS.resolve("examples/notification.published.v1.json"))
                .transform(EnvelopeContractTest::payloadOf),
            "{\"correlationId\":\"req-3f9c2a7d\",\"traceparent\":\"00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01\","
                + "\"actorType\":\"USER\",\"actorId\":\"admin@example.test\"}",
            Instant.parse("2026-11-14T10:00:00Z"),
            0);

    val outbound = new EnvelopeCodec(JSON, "trellis-backend").toOutbound(row);

    val errors =
        schema.validate(
            JSON.readTree(outbound.value()),
            ctx -> ctx.executionConfig(c -> c.formatAssertionsEnabled(true)));
    assertTrue(errors.isEmpty(), () -> "Envelope violates the contract: " + errors);
    assertEquals(
        "01a1d97f-e500-7d85-a591-84b62830fb11", outbound.headers().get(EventHeaders.EVENT_ID));
    assertEquals("1", outbound.headers().get(EventHeaders.EVENT_VERSION));
    assertEquals("req-3f9c2a7d", outbound.headers().get(EventHeaders.CORRELATION_ID));
  }

  @Test
  void sharedExampleRoundTripsThroughTheRecord() throws IOException {
    val example =
        JSON.readTree(
            Files.readString(CONTRACTS.resolve("examples/notification.published.v1.json")));
    val envelope = JSON.treeToValue(example, EventEnvelope.class);
    assertEquals(example, JSON.valueToTree(envelope));
  }

  @Test
  void sessionReplacedEnvelopeAndPayloadValidateAgainstSchemas() throws IOException {
    // Given
    val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    val envelopeSchema =
        registry.getSchema(Files.readString(CONTRACTS.resolve("events/envelope.schema.json")));
    val payloadSchema =
        registry.getSchema(
            Files.readString(CONTRACTS.resolve("events/identity.session.replaced/v1.schema.json")));
    val exampleJson =
        Files.readString(CONTRACTS.resolve("examples/identity.session.replaced.v1.json"));
    val row =
        new PendingRow(
            2L,
            UUID.fromString("01a1d97f-e500-7d85-a591-84b62830fb14"),
            "identity.session.replaced",
            1,
            "UserSession",
            "101",
            "42",
            "identity.session.replaced",
            payloadOf(exampleJson),
            "{\"correlationId\":\"req-7c4d1f9e\","
                + "\"traceparent\":\"00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01\","
                + "\"actorType\":\"USER\",\"actorId\":\"42\"}",
            Instant.parse("2026-12-13T10:00:00Z"),
            0);

    // When
    val outbound = new EnvelopeCodec(JSON, "trellis-backend").toOutbound(row);
    val outboundTree = JSON.readTree(outbound.value());
    val envelopeErrors =
        envelopeSchema.validate(
            outboundTree, ctx -> ctx.executionConfig(c -> c.formatAssertionsEnabled(true)));
    val payloadErrors =
        payloadSchema.validate(
            outboundTree.get("payload"),
            ctx -> ctx.executionConfig(c -> c.formatAssertionsEnabled(true)));
    val exampleTree = JSON.readTree(exampleJson);
    val roundTripped = JSON.valueToTree(JSON.treeToValue(exampleTree, EventEnvelope.class));

    // Then
    assertTrue(envelopeErrors.isEmpty(), () -> "Envelope violates the contract: " + envelopeErrors);
    assertTrue(payloadErrors.isEmpty(), () -> "Payload violates the contract: " + payloadErrors);
    assertEquals(exampleTree, roundTripped);
  }

  /** Every published example, so an event name or payload the schemas refuse cannot ship. */
  @Test
  void everySharedExampleValidatesAgainstItsSchemas() throws IOException {
    // Given
    val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    val envelopeSchema =
        registry.getSchema(Files.readString(CONTRACTS.resolve("events/envelope.schema.json")));
    final List<Path> examples;
    try (val files = Files.list(CONTRACTS.resolve("examples"))) {
      examples = files.filter(file -> file.toString().endsWith(".json")).toList();
    }

    // When
    val violations = new ArrayList<String>();
    for (val example : examples) {
      val tree = JSON.readTree(Files.readString(example));
      val payloadSchema =
          registry.getSchema(
              Files.readString(
                  CONTRACTS.resolve(
                      "events/%s/v%d.schema.json"
                          .formatted(
                              tree.get("eventType").asString(),
                              tree.get("eventVersion").asInt()))));
      envelopeSchema
          .validate(tree, ctx -> ctx.executionConfig(c -> c.formatAssertionsEnabled(true)))
          .forEach(error -> violations.add(example.getFileName() + " " + error));
      payloadSchema
          .validate(
              tree.get("payload"), ctx -> ctx.executionConfig(c -> c.formatAssertionsEnabled(true)))
          .forEach(error -> violations.add(example.getFileName() + " " + error));
    }

    // Then
    assertFalse(examples.isEmpty());
    assertTrue(violations.isEmpty(), () -> "Examples violate the contract: " + violations);
  }

  private static String payloadOf(final String exampleJson) {
    return JSON.readTree(exampleJson).get("payload").toString();
  }
}
