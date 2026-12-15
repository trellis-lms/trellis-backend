package io.trellis.platform.web.graphql;

import graphql.execution.instrumentation.InstrumentationState;
import graphql.execution.instrumentation.SimplePerformantInstrumentation;
import graphql.execution.instrumentation.parameters.InstrumentationFieldFetchParameters;
import graphql.schema.DataFetcher;
import graphql.schema.GraphQLObjectType;
import io.trellis.common.context.RequestContext;
import io.trellis.common.preview.PreviewGuards;

/**
 * Refuses every mutation field under an audience preview, the GraphQL counterpart of the HTTP
 * read-only rule. The refusal is thrown from the field's own fetcher, so the exception resolver
 * answers it like any other platform error and no resolver body runs.
 */
public final class PreviewReadOnlyInstrumentation extends SimplePerformantInstrumentation {
  @Override
  public DataFetcher<?> instrumentDataFetcher(
      final DataFetcher<?> dataFetcher,
      final InstrumentationFieldFetchParameters parameters,
      final InstrumentationState state) {
    final GraphQLObjectType mutation =
        parameters.getExecutionContext().getGraphQLSchema().getMutationType();
    if (mutation == null || !mutation.equals(parameters.getEnvironment().getParentType())) {
      return dataFetcher;
    }
    return environment -> {
      final RequestContext ctx =
          environment.getGraphQlContext().get(GraphQlContextKeys.REQUEST_CONTEXT);
      if (ctx != null && ctx.preview().isPresent()) {
        throw PreviewGuards.readOnly();
      }
      return dataFetcher.get(environment);
    };
  }
}
