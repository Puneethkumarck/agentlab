package com.agentlab.platform.stage;

import com.agentlab.platform.advisor.ModelReplies;

import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.SpecificationVersion;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonPointer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.util.StringUtils;

public final class StageOutput<T> {

  static final String CUT_OFF =
      "the reply was cut off at the output token limit; give a shorter reply";
  static final String EMPTY = "the reply was empty";
  static final String NOT_JSON = "the reply is not one JSON object";
  static final String WRONG_TYPES = "the reply does not fit the expected types";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private static final SchemaRegistryConfig ENGLISH_PROBLEMS =
      SchemaRegistryConfig.builder().locale(Locale.ROOT).build();

  private final String stage;
  private final Class<T> type;
  private final Function<T, List<String>> rules;
  private final String schema;
  private final Schema validator;

  private StageOutput(String stage, Class<T> type, Function<T, List<String>> rules) {
    this.stage = stage;
    this.type = type;
    this.rules = rules;
    this.schema = new BeanOutputConverter<>(type).getJsonSchema();
    this.validator =
        SchemaRegistry.withDefaultDialect(
                SpecificationVersion.DRAFT_2020_12,
                registry -> registry.schemaRegistryConfig(ENGLISH_PROBLEMS))
            .getSchema(schema);
  }

  public static <T> StageOutput<T> of(
      String stage, Class<T> type, Function<T, List<String>> rules) {
    return new StageOutput<>(stage, type, rules);
  }

  public String stage() {
    return stage;
  }

  String schema() {
    return schema;
  }

  StageReply<T> read(@Nullable ChatResponse reply) {
    if (ModelReplies.cutOff(reply)) {
      return new StageReply.Invalid<>(List.of(CUT_OFF));
    }
    return readText(ModelReplies.output(reply).map(AssistantMessage::getText).orElse(null));
  }

  StageReply<T> readText(@Nullable String text) {
    if (!StringUtils.hasText(text)) {
      return new StageReply.Invalid<>(List.of(EMPTY));
    }
    JsonNode json;
    try {
      json = JSON.readTree(text);
    } catch (JacksonException notJson) {
      return new StageReply.Invalid<>(List.of(NOT_JSON));
    }
    return validated(json);
  }

  private StageReply<T> validated(JsonNode json) {
    validator.validate(json).forEach(problem -> correctLetterCase(json, problem));
    var broken = validator.validate(json).stream().map(Object::toString).toList();
    if (!broken.isEmpty()) {
      return new StageReply.Invalid<>(broken);
    }
    T value;
    try {
      value = JSON.treeToValue(json, type);
    } catch (JacksonException outOfRange) {
      return new StageReply.Invalid<>(List.of(WRONG_TYPES));
    }
    var problems = rules.apply(value);
    return problems.isEmpty() ? new StageReply.Valid<>(value) : new StageReply.Invalid<>(problems);
  }

  private static void correctLetterCase(JsonNode json, Error problem) {
    if (!"enum".equals(problem.getKeyword()) || !problem.getInstanceNode().isString()) {
      return;
    }
    var written = problem.getInstanceNode().asString();
    var matches =
        problem
            .getSchemaNode()
            .valueStream()
            .filter(value -> value.isString() && value.asString().equalsIgnoreCase(written))
            .toList();
    if (matches.size() != 1) {
      return;
    }
    var path = JsonPointer.compile(problem.getInstanceLocation().toString());
    switch (json.at(path.head())) {
      case ObjectNode object -> object.set(path.last().getMatchingProperty(), matches.getFirst());
      case ArrayNode array -> array.set(path.last().getMatchingIndex(), matches.getFirst());
      default -> {}
    }
  }
}
