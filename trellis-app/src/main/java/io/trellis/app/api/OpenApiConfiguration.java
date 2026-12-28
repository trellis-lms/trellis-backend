package io.trellis.app.api;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.trellis.assessment.api.dto.RichMark;
import io.trellis.assessment.api.dto.RichNode;
import io.trellis.assessment.api.dto.RichValue;
import io.trellis.assessment.api.live.LiveAnswerAcceptedMessage;
import io.trellis.assessment.api.live.LiveAnswerCommand;
import io.trellis.assessment.api.live.LiveAnswerRefusedMessage;
import io.trellis.assessment.api.live.LiveClientMessageType;
import io.trellis.assessment.api.live.LiveErrorMessage;
import io.trellis.assessment.api.live.LiveFinishedMessage;
import io.trellis.assessment.api.live.LiveHostCommand;
import io.trellis.assessment.api.live.LiveLobbyMessage;
import io.trellis.assessment.api.live.LivePingCommand;
import io.trellis.assessment.api.live.LivePongMessage;
import io.trellis.assessment.api.live.LiveProgressMessage;
import io.trellis.assessment.api.live.LiveQuestionClosedMessage;
import io.trellis.assessment.api.live.LiveQuestionClosingMessage;
import io.trellis.assessment.api.live.LiveQuestionOpenMessage;
import io.trellis.assessment.api.live.LiveQuestionPrepareMessage;
import io.trellis.assessment.api.live.LiveRefusalReason;
import io.trellis.assessment.api.live.LiveRemovalReason;
import io.trellis.assessment.api.live.LiveRemovePlayerCommand;
import io.trellis.assessment.api.live.LiveRemovedMessage;
import io.trellis.assessment.api.live.LiveRoomPausedMessage;
import io.trellis.assessment.api.live.LiveServerMessageType;
import io.trellis.assessment.api.live.LiveSnapshotMessage;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ErrorCode;
import io.trellis.common.error.ProblemFields;
import io.trellis.common.error.ProblemTypes;
import io.trellis.common.security.Permission;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.platform.web.context.ClientUserAgent;
import io.trellis.platform.web.security.ClientAddress;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Shapes the generated OpenAPI document: fixed metadata and server (so the committed file does not
 * depend on the port it was exported from), bearer auth, and the RFC 7807 {@code Problem} schema as
 * the {@code default} response of every operation, so generated clients (TypeScript, Python) get
 * typed errors.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {
  static final String TITLE = "Trellis API";
  static final String VERSION = "v1";
  static final String BEARER = "bearer";
  static final String PROBLEM = "Problem";
  static final String VIOLATION = "Violation";
  static final String DEFAULT_RESPONSE = "default";
  static final String PERMISSION_CODE = "PermissionCode";
  static final String PROBLEM_CODE = "ProblemCode";
  private static final String SCHEMA_REF = "#/components/schemas/";
  private static final String BASE_PACKAGE = "io.trellis";

  /** Clients group operations by tag; the tag is the controller's resource name. */
  private static final String CONTROLLER_SUFFIX = "Controller";

  static {
    // Resolved by the platform's argument resolver, not sent by clients: keep it out of the
    // document.
    SpringDocUtils.getConfig()
        .addRequestWrapperToIgnore(RequestContext.class)
        .addRequestWrapperToIgnore(ClientAddress.class)
        .addRequestWrapperToIgnore(ClientUserAgent.class)
        // A stream is text on the wire; its Java type would otherwise become a schema.
        .replaceWithClass(SseEmitter.class, String.class);
  }

  @Bean
  OpenAPI trellisOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title(TITLE)
                .version(VERSION)
                .description(
                    "Trellis REST API. Errors are RFC 7807 problems "
                        + "(application/problem+json)."))
        .servers(List.of(new Server().url("/")))
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme(BEARER)
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList(BEARER));
  }

  @Bean
  OpenApiCustomizer problemResponses() {
    return openApi -> {
      openApi
          .getComponents()
          .addSchemas(VIOLATION, violationSchema())
          .addSchemas(PROBLEM, problemSchema());
      ApiResponse problem =
          new ApiResponse()
              .description("Error (RFC 7807 problem details)")
              .content(
                  new Content()
                      .addMediaType(
                          ProblemTypes.MEDIA_TYPE,
                          new MediaType().schema(new Schema<>().$ref(SCHEMA_REF + PROBLEM))));
      openApi
          .getPaths()
          .values()
          .forEach(
              path ->
                  path.readOperations()
                      .forEach(op -> op.getResponses().addApiResponse(DEFAULT_RESPONSE, problem)));
    };
  }

  /**
   * Tag = resource name ({@code notification}), not the class name ({@code
   * notification-controller}).
   */
  @Bean
  OperationCustomizer resourceTags() {
    return (operation, handler) -> {
      String simpleName = handler.getBeanType().getSimpleName();
      String resource =
          simpleName.endsWith(CONTROLLER_SUFFIX)
              ? simpleName.substring(0, simpleName.length() - CONTROLLER_SUFFIX.length())
              : simpleName;
      return operation.tags(
          List.of(resource.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT)));
    };
  }

  /**
   * The editor's document tree: springdoc loses the recursion and reads an attribute value as any
   * type, so the three schemas are stated here.
   */
  @Bean
  OpenApiCustomizer richDocumentSchemas() {
    return openApi ->
        openApi
            .getComponents()
            .addSchemas(RichValue.class.getSimpleName(), richValueSchema())
            .addSchemas(RichMark.class.getSimpleName(), richMarkSchema())
            .addSchemas(RichNode.class.getSimpleName(), richNodeSchema());
  }

  /**
   * The messages of the live WebSocket (ADR 0023). No operation refers to them; they are listed so
   * that generated clients get their types with the rest.
   */
  private static final List<Class<?>> LIVE_MESSAGES =
      List.of(
          LiveAnswerAcceptedMessage.class,
          LiveAnswerCommand.class,
          LiveAnswerRefusedMessage.class,
          LiveClientMessageType.class,
          LiveErrorMessage.class,
          LiveFinishedMessage.class,
          LiveHostCommand.class,
          LiveLobbyMessage.class,
          LivePingCommand.class,
          LivePongMessage.class,
          LiveProgressMessage.class,
          LiveQuestionClosedMessage.class,
          LiveQuestionClosingMessage.class,
          LiveQuestionOpenMessage.class,
          LiveQuestionPrepareMessage.class,
          LiveRefusalReason.class,
          LiveRemovalReason.class,
          LiveRemovePlayerCommand.class,
          LiveRemovedMessage.class,
          LiveRoomPausedMessage.class,
          LiveServerMessageType.class,
          LiveSnapshotMessage.class);

  @Bean
  OpenApiCustomizer liveMessageSchemas() {
    return openApi -> {
      final ModelConverters converters =
          ModelConverters.getInstance(openApi.getSpecVersion() == SpecVersion.V31);
      LIVE_MESSAGES.forEach(
          type ->
              converters.readAll(type).forEach(openApi.getComponents().getSchemas()::putIfAbsent));
    };
  }

  /**
   * The permission names and problem codes this server uses, so that a client can prove it waits
   * for none it never sends. No field refers to them: the fields stay plain strings, and a new name
   * breaks nobody.
   */
  @Bean
  OpenApiCustomizer publishedNames(PermissionRegistry permissions) {
    return openApi ->
        openApi
            .getComponents()
            .addSchemas(
                PERMISSION_CODE,
                namesSchema(
                    "Every permission the server can grant.",
                    permissions.all().stream().map(Permission::value)))
            .addSchemas(
                PROBLEM_CODE,
                namesSchema("Every code a Problem of this server can carry.", problemCodes()));
  }

  private static Stream<String> problemCodes() {
    final ClassPathScanningCandidateComponentProvider scanner =
        new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));
    return scanner.findCandidateComponents(BASE_PACKAGE).stream()
        .map(BeanDefinition::getBeanClassName)
        .map(name -> ClassUtils.resolveClassName(name, ErrorCode.class.getClassLoader()))
        .flatMap(type -> Stream.of(type.getEnumConstants()))
        .map(constant -> ((ErrorCode) constant).code());
  }

  private static Schema<?> namesSchema(String description, Stream<String> names) {
    final StringSchema schema = new StringSchema();
    schema.setDescription(description);
    schema.setEnum(names.distinct().sorted().toList());
    return schema;
  }

  private static Schema<?> richValueSchema() {
    return new ComposedSchema()
        .addAnyOfItem(new StringSchema())
        .addAnyOfItem(new NumberSchema())
        .addAnyOfItem(new BooleanSchema())
        .addAnyOfItem(new ArraySchema().items(new IntegerSchema()));
  }

  private static Schema<?> richMarkSchema() {
    ObjectSchema schema = new ObjectSchema();
    schema.addProperty("type", new StringSchema()).addProperty("attrs", richAttributes());
    schema.setRequired(List.of("type"));
    return schema;
  }

  private static Schema<?> richNodeSchema() {
    ObjectSchema schema = new ObjectSchema();
    schema
        .addProperty("type", new StringSchema())
        .addProperty("text", new StringSchema())
        .addProperty("attrs", richAttributes())
        .addProperty("marks", new ArraySchema().items(ref(RichMark.class)))
        .addProperty("content", new ArraySchema().items(ref(RichNode.class)));
    schema.setRequired(List.of("type"));
    return schema;
  }

  private static Schema<?> richAttributes() {
    return new ObjectSchema().additionalProperties(ref(RichValue.class));
  }

  private static Schema<?> ref(Class<?> type) {
    return new Schema<>().$ref(SCHEMA_REF + type.getSimpleName());
  }

  private static Schema<?> violationSchema() {
    ObjectSchema schema = new ObjectSchema();
    schema
        .addProperty("field", new StringSchema())
        .addProperty("code", new StringSchema())
        .addProperty("message", new StringSchema());
    schema.setRequired(List.of("field", "code", "message"));
    return schema;
  }

  private static Schema<?> problemSchema() {
    ObjectSchema schema = new ObjectSchema();
    schema
        .description("RFC 7807 problem details plus Trellis extensions")
        .addProperty(ProblemFields.TYPE, new StringSchema())
        .addProperty(ProblemFields.TITLE, new StringSchema())
        .addProperty(ProblemFields.STATUS, new IntegerSchema())
        .addProperty(ProblemFields.DETAIL, new StringSchema())
        .addProperty(ProblemFields.INSTANCE, new StringSchema())
        .addProperty(ProblemFields.CODE, new StringSchema())
        .addProperty(ProblemFields.CORRELATION_ID, new StringSchema())
        .addProperty(ProblemFields.TRACE_ID, new StringSchema())
        .addProperty(
            ProblemFields.ERRORS,
            new ArraySchema().items(new Schema<>().$ref(SCHEMA_REF + VIOLATION)));
    schema.setRequired(
        List.of(ProblemFields.TYPE, ProblemFields.TITLE, ProblemFields.STATUS, ProblemFields.CODE));
    return schema;
  }
}
