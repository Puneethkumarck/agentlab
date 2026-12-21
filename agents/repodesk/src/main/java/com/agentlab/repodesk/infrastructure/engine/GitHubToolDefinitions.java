package com.agentlab.repodesk.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.core.io.ClassPathResource;

@NoArgsConstructor(access = PRIVATE)
final class GitHubToolDefinitions {

  static final String SERVER_VERSION = "v2.4.1";

  private static final String PREFIX = "github_";
  private static final Set<String> SET_BY_CODE =
      Set.of(
          "owner",
          "repo",
          "ref",
          "sha",
          "fields",
          "perPage",
          "sort",
          "order",
          "orderBy",
          "direction",
          "field_filters",
          "workflow_jobs_filter",
          "failed_only",
          "return_content",
          "tail_lines");
  private static final Map<String, String> REWORDED =
      Map.of(
          " with failed_only=true",
          "",
          "Required when failed_only is true to get logs for all failed jobs in the run.",
          "Gives the logs of all failed jobs in the run.",
          "list workflows in a repository, or list workflow runs, jobs, and artifacts for a"
              + " specific workflow or workflow run",
          "list workflow runs, or the jobs of one run",
          "'list_workflow_jobs' and 'list_workflow_run_artifacts' methods",
          "'list_workflow_jobs' method",
          "Search issues using natural-language semantic matching. Best for conceptual or"
              + " paraphrased queries (e.g. \"login fails after password reset\"). Already scoped to"
              + " is:issue. Filter by planning status with the status: qualifier, for example"
              + " status:\"In progress\". Statuses: Draft, Backlog, Todo, In progress, In review,"
              + " Done, Not planned, Duplicate.",
          "Search for issues using GitHub issues search syntax, already scoped to is:issue. An"
              + " issue is found when it holds every word, so use one or two words.",
          "The search query, as natural language. When the user gives alternative wordings,"
              + " include them as plain words rather than joining them with OR.",
          "Search query using GitHub issues search syntax");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  static ToolDefinition of(String serverTool) {
    return of(serverTool, List.of());
  }

  static ToolDefinition of(String serverTool, List<String> methods) {
    var tool =
        StreamSupport.stream(serverTools().spliterator(), false)
            .filter(candidate -> serverTool.equals(candidate.get("name").asString()))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No GitHub tool " + serverTool));
    var schema = (ObjectNode) tool.get("inputSchema");
    withoutSetByCode(schema);
    if (!methods.isEmpty()) {
      withOnly(methods, (ObjectNode) schema.get("properties"));
    }
    return ToolDefinition.builder()
        .name(PREFIX + serverTool)
        .description(reworded(tool.get("description").asString()).strip())
        .inputSchema(reworded(JSON.writeValueAsString(schema)))
        .build();
  }

  private static String reworded(String text) {
    var changed = text;
    for (var wording : REWORDED.entrySet()) {
      changed = changed.replace(wording.getKey(), wording.getValue());
    }
    return changed;
  }

  private static void withoutSetByCode(ObjectNode schema) {
    ((ObjectNode) schema.get("properties")).remove(SET_BY_CODE);
    if (schema.get("required") instanceof ArrayNode required) {
      required.removeIf(name -> SET_BY_CODE.contains(name.asString()));
      if (required.isEmpty()) {
        schema.remove("required");
      }
    }
  }

  private static void withOnly(List<String> methods, ObjectNode parameters) {
    var offered = (ArrayNode) parameters.get("method").get("enum");
    var dropped = new HashSet<String>();
    offered.forEach(method -> dropped.add(method.asString()));
    methods.forEach(dropped::remove);
    offered.removeIf(method -> dropped.contains(method.asString()));
    parameters.forEach(parameter -> {
      if (parameter.path("description").isString()) {
        ((ObjectNode) parameter)
            .put("description", without(dropped, methods, parameter.get("description").asString()));
      }
    });
    parameters.propertyNames().stream()
        .filter(name -> parameters.get(name).path("description").asString("").isBlank())
        .toList()
        .forEach(parameters::remove);
  }

  private static String without(Set<String> dropped, List<String> kept, String description) {
    return description
        .lines()
        .filter(line -> names(line, kept) || !names(line, dropped))
        .collect(Collectors.joining("\n"));
  }

  private static boolean names(String line, Collection<String> methods) {
    return Arrays.stream(line.split("\\W+")).anyMatch(methods::contains);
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
