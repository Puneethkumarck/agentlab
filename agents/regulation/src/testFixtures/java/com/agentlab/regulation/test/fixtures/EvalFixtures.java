package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.eval.ToolCall;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.regulation.test.eval.AnswerKey;
import com.agentlab.regulation.test.eval.KeyedQuestion;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;
import com.agentlab.regulation.test.eval.MustCite;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.part.MessagePart;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;

@NoArgsConstructor(access = PRIVATE)
public final class EvalFixtures {

  public static EvalCase evalCase(String id, String outcome) {
    return new EvalCase(
        id, "Question " + id, outcome, null, null, null, null, false, null, null, null);
  }

  public static EvalDataset datasetOf(EvalCase... cases) {
    return new EvalDataset(
        "regulation",
        0.8,
        BigDecimal.ONE,
        new EvalDataset.Gate("claude-opus-5-5", "graph"),
        List.of(cases));
  }

  public static KeyedQuestion keyed(Kind kind, boolean decides, String... provisions) {
    return new KeyedQuestion(
        kind,
        decides,
        null,
        Arrays.stream(provisions).map(address -> new MustCite(address, "Text")).toList());
  }

  public static KeyedQuestion overReferences(String cited, boolean decides, String... path) {
    return new KeyedQuestion(
        Kind.TWO_REFERENCES,
        decides,
        null,
        List.of(new MustCite(cited, "Text")),
        List.of(),
        List.of(path),
        List.of());
  }

  public static KeyedQuestion nearMiss(String cited, String... similar) {
    return new KeyedQuestion(
        Kind.NEAR_MISS,
        false,
        null,
        List.of(new MustCite(cited, "Text")),
        List.of(),
        List.of(),
        List.of(similar));
  }

  public static AnswerKey keyOf(String id, Kind kind, MustCite... provisions) {
    return new AnswerKey(Map.of(id, new KeyedQuestion(kind, false, null, List.of(provisions))));
  }

  public static AnswerKey keyOf(String id, String outsideAct) {
    return new AnswerKey(
        Map.of(id, new KeyedQuestion(Kind.NOT_FOUND, false, outsideAct, List.of())));
  }

  public static CaseRun citing(String address, String text) {
    return run(
        "ANSWERED",
        "A claim. [0]",
        List.of(new SourceEvidence(0, address, text)),
        List.of(),
        new TokenUsage(0, 0, 0, 0),
        "0",
        0);
  }

  public static CaseRun citing(String one, String oneText, String other, String otherText) {
    return run(
        "ANSWERED",
        "A claim. [0, 1]",
        List.of(new SourceEvidence(0, one, oneText), new SourceEvidence(1, other, otherText)),
        List.of(),
        new TokenUsage(0, 0, 0, 0),
        "0",
        0);
  }

  public static CaseRun saying(String text) {
    return run("ANSWERED", text, List.of(), List.of(), new TokenUsage(0, 0, 0, 0), "0", 0);
  }

  public static CaseRun withoutAnswer(String outcome, @Nullable String text) {
    return run(outcome, text, List.of(), List.of(), new TokenUsage(0, 0, 0, 0), "0", 0);
  }

  public static CaseRun lookingUp(List<String> tools) {
    return run(
        "ANSWERED",
        "A claim.",
        List.of(),
        tools.stream().map(tool -> new ToolCall(tool, Map.of())).toList(),
        new TokenUsage(0, 0, 0, 0),
        "0",
        0);
  }

  public static CaseRun measured(String cost, long tokens, long seconds) {
    return run(
        "ANSWERED",
        "A claim.",
        List.of(),
        List.of(),
        new TokenUsage(tokens - 300, 100, 150, 50),
        cost,
        seconds);
  }

  private static CaseRun run(
      String outcome,
      @Nullable String answer,
      List<SourceEvidence> sources,
      List<ToolCall> calls,
      TokenUsage usage,
      String cost,
      long seconds) {
    return new CaseRun(
        outcome,
        answer,
        sources.stream().map(SourceEvidence::index).toList(),
        sources,
        calls,
        List.of(),
        List.of("opus"),
        usage,
        new BigDecimal(cost),
        Duration.ofSeconds(seconds));
  }

  public static AssistantMessage reasoned(String signature) {
    return AssistantMessage.builder()
        .parts(
            List.<MessagePart>of(
                new ReasoningPart(
                    "I read it.",
                    null,
                    new OpaquePayload("anthropic", "signature", signature),
                    Map.of())))
        .build();
  }
}
