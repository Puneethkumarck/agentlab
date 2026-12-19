package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;

class ModelRequestBusinessTest extends SlackBusinessTest {

  @Test
  void shouldSendThePinnedModelTheThreeToolsAndNoSamplingParameters() {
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
        .containsExactly("final_answer", "github_get_file_contents", "github_search_code");
    assertThat(tools.get(1).at("/input_schema/properties").propertyNames()).containsExactly("path");
    assertThat(tools.get(2).at("/input_schema/properties").propertyNames())
        .containsExactlyInAnyOrder("query", "page");
    assertThat(request.get("messages").toString())
        .contains("<question>\\nWhere is the limit? &lt;script&gt;\\n</question>");
    assertThat(request.get("system").toString())
        .contains("acme/shop", "openspec/changes/archive")
        .doesNotContain("%REPOSITORY%", "%OLD_PLANS%");
  }
}
