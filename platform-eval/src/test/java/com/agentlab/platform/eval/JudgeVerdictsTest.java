package com.agentlab.platform.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.JudgeVerdict.Result;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class JudgeVerdictsTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final BigDecimal COST = new BigDecimal("0.0025");

  @Test
  void shouldReadPassWithItsReason() {
    // when
    var verdict =
        JudgeVerdicts.parse(
            "{\"verdict\":\"pass\",\"reason\":\"The rate is in source 0.\"}", "v1", COST);

    // then
    assertThat(verdict)
        .isEqualTo(new JudgeVerdict(Result.PASS, "The rate is in source 0.", "v1", COST));
  }

  @Test
  void shouldReadFailInsideMarkdownCodeFence() {
    // when
    var verdict =
        JudgeVerdicts.parse(
            "```json\n{\"verdict\": \"FAIL\", \"reason\": \"No source gives 1521.\"}\n```",
            "v1",
            COST);

    // then
    assertThat(verdict)
        .isEqualTo(new JudgeVerdict(Result.FAIL, "No source gives 1521.", "v1", COST));
  }

  @Test
  void shouldGiveErrorForProse() {
    // when
    var verdict = JudgeVerdicts.parse("The answer looks supported.", "v1", COST);

    // then
    assertThat(verdict)
        .isEqualTo(
            new JudgeVerdict(
                Result.ERROR, "unreadable judge reply: The answer looks supported.", "v1", COST));
  }

  @Test
  void shouldGiveErrorForUnknownVerdict() {
    // when
    var verdict =
        JudgeVerdicts.parse("{\"verdict\":\"partly\",\"reason\":\"Some claims.\"}", "v1", COST);

    // then
    assertThat(verdict.result()).isEqualTo(Result.ERROR);
  }

  @Test
  void shouldGiveErrorForBlankReason() {
    // when
    var verdict = JudgeVerdicts.parse("{\"verdict\":\"pass\",\"reason\":\" \"}", "v1", COST);

    // then
    assertThat(verdict.result()).isEqualTo(Result.ERROR);
  }

  @Test
  void shouldGiveErrorForScore() {
    // when
    var verdict = JudgeVerdicts.parse("{\"verdict\":4,\"reason\":\"Mostly fine.\"}", "v1", COST);

    // then
    assertThat(verdict.result()).isEqualTo(Result.ERROR);
  }

  @Test
  void shouldCutALongUnreadableReply() {
    // when
    var verdict = JudgeVerdicts.parse("x".repeat(500), "v1", COST);

    // then
    assertThat(verdict.reason()).isEqualTo("unreadable judge reply: " + "x".repeat(200) + "…");
  }

  @Test
  void shouldOfferASchemaOfOneVerdictAndOneReasonAndNothingElse() {
    // when
    var schema = JSON.readTree(JudgeVerdicts.SCHEMA);

    // then
    assertThat(schema)
        .isEqualTo(
            JSON.readTree(
                """
                {"type":"object",
                 "properties":{"verdict":{"type":"string","enum":["pass","fail"]},
                               "reason":{"type":"string"}},
                 "required":["verdict","reason"],
                 "additionalProperties":false}
                """));
  }
}
