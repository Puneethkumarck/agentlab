package com.agentlab.repodesk.infrastructure.engine;

import static java.util.Locale.ROOT;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.function.BiFunction;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;

@RequiredArgsConstructor
final class RepositoryTool<A> implements ToolCallback {

  private static final Pattern SNAKE = Pattern.compile("_([a-z])");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ToolDefinition definition;
  private final Class<A> argumentsType;
  private final BiFunction<A, AnswerRunContext, Object> tool;

  @Override
  public ToolDefinition getToolDefinition() {
    return definition;
  }

  @Override
  public String call(String toolInput) {
    throw new UnsupportedOperationException("A repository tool needs its run");
  }

  @Override
  public String call(String toolInput, @Nullable ToolContext context) {
    if (context == null) {
      return call(toolInput);
    }
    try {
      return JSON.writeValueAsString(
          tool.apply(arguments(toolInput), AnswerRunContext.from(context)));
    } catch (RuntimeException failure) {
      throw new ToolExecutionException(definition, failure);
    }
  }

  private A arguments(String toolInput) {
    try {
      return JSON.treeToValue(camelCased(JSON.readTree(toolInput)), argumentsType);
    } catch (JacksonException unreadable) {
      throw InvalidToolArgumentException.because("The arguments do not fit the tool's schema");
    }
  }

  private static JsonNode camelCased(JsonNode node) {
    if (!node.isObject()) {
      return node;
    }
    var renamed = JSON.createObjectNode();
    node.properties()
        .forEach(field ->
            renamed.set(
                SNAKE.matcher(field.getKey()).replaceAll(part -> part.group(1).toUpperCase(ROOT)),
                camelCased(field.getValue())));
    return renamed;
  }
}
