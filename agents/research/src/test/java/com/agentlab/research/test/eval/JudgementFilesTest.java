package com.agentlab.research.test.eval;

import static com.agentlab.research.test.fixtures.SourceEvidenceFixtures.CONVERTED_RATE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.run.TokenUsage;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JudgementFilesTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final EvalCase RATE_CASE =
      new EvalCase("rate-nok", "100 NOK?", "ANSWERED", null, null, null, null, false, null, null);
  private static final CaseRun RUN =
      new CaseRun(
          "ANSWERED",
          "100 NOK is 8.51 EUR.",
          List.of(0),
          List.of(CONVERTED_RATE),
          List.of(),
          List.of(),
          List.of("claude-opus-5-5"),
          TokenUsage.NONE,
          BigDecimal.ZERO,
          Duration.ZERO);

  @TempDir Path dir;

  @Test
  void shouldWriteTheJudgeInputAndVerdictBesideTheTranscript() throws IOException {
    // given
    var result =
        new CaseResult(
            RATE_CASE,
            RUN,
            List.of(),
            new CaseResult.Judgement(
                new JudgeInput("100 NOK is 8.51 EUR.", List.of(CONVERTED_RATE)),
                new JudgeVerdict(
                    JudgeVerdict.Result.FAIL,
                    "8.51 is not in source 0.",
                    "v1",
                    new BigDecimal("0.0021"))));

    // when
    JudgementFiles.write(dir, "claude-sonnet-5-5", result);

    // then
    assertThat(JSON.readTree(dir.resolve("rate-nok.judge.json").toFile()))
        .isEqualTo(
            JSON.readTree(
                """
                {"case":"rate-nok","judgeModel":"claude-sonnet-5-5","promptVersion":"v1",
                 "verdict":"FAIL","reason":"8.51 is not in source 0.","costUsd":0.0021,
                 "answer":"100 NOK is 8.51 EUR.",
                 "sources":[{"index":0,"source":%s,"toolResult":%s}]}
                """
                    .formatted(
                        JSON.writeValueAsString(CONVERTED_RATE.source()),
                        JSON.writeValueAsString(CONVERTED_RATE.toolResult()))));
  }

  @Test
  void shouldWriteNothingForACaseTheJudgeDidNotSee() {
    // given
    var result = new CaseResult(RATE_CASE, RUN, List.of());

    // when
    JudgementFiles.write(dir, "claude-sonnet-5-5", result);

    // then
    assertThat(dir).isEmptyDirectory();
  }

  @Test
  void shouldClearOnlyTheJudgeFilesOfAnEarlierRun() throws IOException {
    // given
    Files.writeString(dir.resolve("rate-nok.json"), "{}");
    Files.writeString(dir.resolve("rate-nok.judge.json"), "{}");

    // when
    JudgementFiles.clear(dir);

    // then
    assertThat(dir).isDirectoryContaining("glob:**/rate-nok.json");
    assertThat(dir).isDirectoryNotContaining("glob:**/rate-nok.judge.json");
  }

  @Test
  void shouldClearNothingWhenNoRunWroteTheDirectoryYet() {
    // when
    JudgementFiles.clear(dir.resolve("framework"));

    // then
    assertThat(dir.resolve("framework")).doesNotExist();
  }
}
