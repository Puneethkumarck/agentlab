package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;

class ModelRequestBusinessTest extends SlackBusinessTest {

  @Test
  void shouldSendThePinnedModelTheTenToolsAndNoSamplingParameters() {
    // when
    var reply = replyTo("Where is the limit? <script>");

    // then
    assertThat(reply).isEqualTo(REPLY);
    var request = anthropic.messageRequests().getFirst();
    assertThat(request.get("model").asString()).isEqualTo("claude-opus-5-5");
    assertThat(request.get("max_tokens").asInt()).isEqualTo(8192);
    assertThat(request.at("/output_config/effort").asString()).isEqualTo("medium");
    assertThat(request.propertyNames()).doesNotContain("temperature", "top_p", "top_k");
    var tools = StreamSupport.stream(request.get("tools").spliterator(), false).toList();
    assertThat(tools)
        .extracting(tool -> tool.get("name").asString())
        .containsExactly(
            "final_answer",
            "github_actions_list",
            "github_get_file_contents",
            "github_get_job_logs",
            "github_issue_read",
            "github_list_issues",
            "github_pull_request_read",
            "github_search_code",
            "github_search_issues",
            "github_search_pull_requests");
    assertThat(tools)
        .allSatisfy(tool ->
            assertThat(tool.at("/input_schema/properties").propertyNames())
                .doesNotContain("owner", "repo", "ref", "sha", "fields", "perPage"));
    assertThat(tools.getFirst().at("/input_schema/properties").propertyNames())
        .containsExactly("kind", "plain", "details", "table", "diagram", "sources", "notFound");
    assertThat(tools.get(2).at("/input_schema/properties").propertyNames()).containsExactly("path");
    assertThat(tools.get(7).at("/input_schema/properties").propertyNames())
        .containsExactlyInAnyOrder("query", "page");
    assertThat(tools)
        .extracting(tool -> tool.at("/input_schema/properties/method/enum").toString())
        .contains(
            "[\"get\",\"get_comments\"]",
            "[\"get\",\"get_files\",\"get_reviews\",\"get_comments\"]",
            "[\"list_workflow_runs\",\"list_workflow_jobs\"]");
    assertThat(request.get("messages").toString())
        .contains("<question>\\nWhere is the limit? &lt;script&gt;\\n</question>");
    assertThat(request.get("system").toString())
        .contains("acme/shop", "openspec/changes/archive", "at most 16 steps")
        .doesNotContain("%REPOSITORY%", "%OLD_PLANS%", "%EVAL_", "%MAX_STEPS%");
  }
}
