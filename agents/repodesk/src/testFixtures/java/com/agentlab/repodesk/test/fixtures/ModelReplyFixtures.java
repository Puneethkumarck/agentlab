package com.agentlab.repodesk.test.fixtures;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class ModelReplyFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static String readsFile(String path) {
    return reads(Map.of("path", path));
  }

  public static String reads(Map<String, Object> arguments) {
    return uses("github_get_file_contents", arguments);
  }

  public static String searches(String query) {
    return uses("github_search_code", Map.of("query", query));
  }

  public static String answers(String plain, String details, Integer... sources) {
    return answersAs("code", plain, details, sources);
  }

  public static String answersAs(String kind, String plain, String details, Integer... sources) {
    return uses(
        "final_answer",
        Map.of("kind", kind, "plain", plain, "details", details, "sources", List.of(sources)));
  }

  public static String answersWithTable(
      List<String> columns, List<List<String>> rows, Integer... sources) {
    return uses(
        "final_answer",
        Map.of(
            "kind", "status",
            "plain", "Three things wait.",
            "details", "The table shows each one.",
            "table", Map.of("columns", columns, "rows", rows),
            "sources", List.of(sources)));
  }

  public static String answersWithDiagram(String plain, String from, String to) {
    return uses(
        "final_answer",
        Map.of(
            "kind",
            "explanation",
            "plain",
            plain,
            "details",
            "A person approves each one.",
            "diagram",
            Map.of(
                "boxes", List.of("Refund", "Person", "Payment"),
                "arrows",
                    List.of(
                        Map.of("from", from, "to", to, "label", "waits for"),
                        Map.of("from", "Person", "to", "Payment", "label", "approves"))),
            "sources",
            List.of(1)));
  }

  public static String findsNothing(String missing) {
    return uses("final_answer", Map.of("notFound", missing));
  }

  public static String uses(String tool, Map<String, Object> arguments) {
    var input = JSON.writeValueAsString(arguments);
    return toolUse("toolu_" + Integer.toHexString(input.hashCode()), tool, input);
  }
}
