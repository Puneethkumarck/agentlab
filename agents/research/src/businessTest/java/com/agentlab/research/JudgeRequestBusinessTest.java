package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.research.test.fixtures.SourceEvidenceFixtures.CONVERTED_RATE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalDataset.JudgeSettings;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.eval.test.support.JudgeFactory;
import com.agentlab.platform.model.AgentModelProperties;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

class JudgeRequestBusinessTest extends BusinessTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String SONNET = "claude-sonnet-5-5";

  @Autowired private ChatModel chatModel;
  @Autowired private AgentModelProperties model;

  JudgeRequestBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldSendTheJudgeModelMaxTokensEffortAndSchemaAndNoSamplingOrTools() {
    // given
    anthropic.stubConversationFor(
        SONNET, endTurn("{\"verdict\":\"pass\",\"reason\":\"Source 0 gives the rate.\"}"));
    var judge =
        JudgeFactory.groundedness(
                "groundedness-judge", new JudgeSettings(SONNET, "v1"), model, chatModel)
            .orElseThrow();

    // when
    var verdict = judge.judge(new JudgeInput("100 NOK is 8.51 EUR.", List.of(CONVERTED_RATE)));

    // then
    var request = (ObjectNode) anthropic.messageRequestsFor(SONNET).getFirst();
    request.remove(List.of("messages", "system"));
    assertThat(verdict.result()).isEqualTo(JudgeVerdict.Result.PASS);
    assertThat(request)
        .isEqualTo(
            JSON.readTree(
                """
                {"model":"claude-sonnet-5-5","max_tokens":8192,
                 "output_config":{"effort":"medium",
                   "format":{"type":"json_schema",
                     "schema":{"type":"object",
                       "properties":{"verdict":{"type":"string","enum":["pass","fail"]},
                                     "reason":{"type":"string"}},
                       "required":["verdict","reason"],"additionalProperties":false}}}}
                """));
  }
}
