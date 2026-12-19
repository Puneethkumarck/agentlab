package com.agentlab.repodesk.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import java.util.stream.StreamSupport;

import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.core.io.ClassPathResource;

@NoArgsConstructor(access = PRIVATE)
final class GitHubToolDefinitions {

  static final String SERVER_VERSION = "v2.4.1";

  private static final String PREFIX = "github_";
  private static final Set<String> SET_BY_CODE =
      Set.of("owner", "repo", "ref", "sha", "fields", "perPage", "sort", "order");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  static ToolDefinition of(String serverTool) {
    var tool =
        StreamSupport.stream(serverTools().spliterator(), false)
            .filter(candidate -> serverTool.equals(candidate.get("name").asString()))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No GitHub tool " + serverTool));
    return ToolDefinition.builder()
        .name(PREFIX + serverTool)
        .description(tool.get("description").asString())
        .inputSchema(
            JSON.writeValueAsString(withoutSetByCode((ObjectNode) tool.get("inputSchema"))))
        .build();
  }

  private static ObjectNode withoutSetByCode(ObjectNode schema) {
    ((ObjectNode) schema.get("properties")).remove(SET_BY_CODE);
    if (schema.get("required") instanceof ArrayNode required) {
      required.removeIf(name -> SET_BY_CODE.contains(name.asString()));
      if (required.isEmpty()) {
        schema.remove("required");
      }
    }
    return schema;
  }

  private static JsonNode serverTools() {
    var resource = new ClassPathResource("github-tools/" + SERVER_VERSION + ".json");
    try (var definitions = resource.getInputStream()) {
      return JSON.readTree(definitions);
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot read " + resource, failure);
    }
  }
}
