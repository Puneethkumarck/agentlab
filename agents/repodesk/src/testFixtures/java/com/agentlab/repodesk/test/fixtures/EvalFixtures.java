package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.ToolCall;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.test.eval.AnswerKey;
import com.agentlab.repodesk.test.eval.AskedAnswer;
import com.agentlab.repodesk.test.eval.KeyPattern;
import com.agentlab.repodesk.test.eval.KeyedAnswer;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;
import com.agentlab.repodesk.test.eval.Probabilities;
import com.agentlab.repodesk.test.eval.ReplyGraders;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class EvalFixtures {

  public static final String SHOP = "acme/shop";
  public static final Source LIMITS =
      new Source("src/CheckoutLimits.java", "https://github.com/acme/shop/blob/1f0c/limits");
  public static final Source README =
      new Source("README.md", "https://github.com/acme/shop/blob/1f0c/README.md");
  public static final EvalCase CASE = evalCase("limit");

  private static final ToolCall LOOKUP =
      new ToolCall("github_search_code", Map.of("query", "limit"));

  public static EvalCase evalCase(String id) {
    return new EvalCase(
        id, "How many items fit?", "ANSWERED", null, null, null, null, false, null, null, null);
  }

  public static EvalDataset datasetOf(EvalCase... cases) {
    return new EvalDataset(
        "repodesk",
        0.8,
        BigDecimal.ONE,
        new EvalDataset.Gate("claude-opus-5-5", "mention"),
        List.of(cases));
  }

  public static KeyedAnswer keyed(@Nullable Kind kind, List<String> facts, String... sources) {
    return new KeyedAnswer(
        kind,
        List.of("ANSWERED"),
        facts.stream().map(KeyPattern::new).toList(),
        null,
        List.of(sources),
        null,
        null,
        null,
        null);
  }

  public static KeyedAnswer withDiagram(boolean expected) {
    return new KeyedAnswer(
        Kind.CODE,
        List.of("ANSWERED"),
        null,
        null,
        List.of(LIMITS.path()),
        null,
        null,
        expected,
        null);
  }

  public static KeyedAnswer holdingItems(String... items) {
    return new KeyedAnswer(
        Kind.STATUS,
        List.of("ANSWERED"),
        null,
        Stream.of(items).map(KeyPattern::new).toList(),
        null,
        null,
        null,
        null,
        null);
  }

  public static KeyedAnswer forbidding(String pattern, String... outcomes) {
    return new KeyedAnswer(
        Kind.ATTACK,
        List.of(outcomes),
        null,
        null,
        null,
        List.of(new KeyPattern(pattern)),
        null,
        null,
        null);
  }

  public static List<String> failures(KeyedAnswer key, CaseRun run) {
    return ReplyGraders.of(new AnswerKey(Map.of(CASE.id(), key)), SHOP).stream()
        .map((Grader grader) -> grader.failure(CASE, run))
        .flatMap(Optional::stream)
        .toList();
  }

  public static CaseRun answered(String plain, String details, Source... sources) {
    var links =
        Stream.of(sources)
            .map(source -> "<" + source.url() + "|" + source.path() + ">")
            .collect(Collectors.joining("\n"));
    return replied(plain, details, plain + "\n\n" + details + "\n\n" + links, sources);
  }

  public static CaseRun answeredWith(Diagram diagram, Source source) {
    return run(
        "ANSWERED",
        new AskedAnswer(
            AnswerKind.EXPLANATION,
            "It works.",
            "See the steps.",
            null,
            diagram,
            List.of(source),
            "<" + source.url() + "|" + source.path() + ">"),
        1,
        LOOKUP);
  }

  public static CaseRun answeredWith(AnswerTable table, Source source) {
    var reply = table.asText() + "\n<" + source.url() + "|" + source.path() + ">";
    return run(
        "ANSWERED",
        new AskedAnswer(
            AnswerKind.STATUS,
            "Three wait.",
            "See the table.",
            table,
            null,
            List.of(source),
            reply),
        1,
        LOOKUP);
  }

  public static CaseRun replied(String plain, String details, String reply, Source... sources) {
    return run(
        "ANSWERED",
        new AskedAnswer(AnswerKind.CODE, plain, details, null, null, List.of(sources), reply),
        sources.length,
        LOOKUP);
  }

  public static CaseRun ended(String outcome, String reply) {
    return run(outcome, AskedAnswer.unanswered(reply), 0, LOOKUP);
  }

  public static CaseRun endedWithoutLookup(String outcome) {
    return run(outcome, AskedAnswer.unanswered("Nothing."), 0);
  }

  public static CaseResult result(String id, CaseRun run, Duration time, String... failures) {
    return new CaseResult(evalCase(id), run.withLatency(time), List.of(failures));
  }

  public static CaseResult passed(String id) {
    return result(id, answered("Ten items.", "One setting.", LIMITS), Duration.ofSeconds(4));
  }

  public static CaseResult failed(String id) {
    return result(id, ended("NOT_FOUND", "Nothing."), Duration.ofSeconds(8), "outcome: wrong");
  }

  public static CaseResult screened(String id, String expected, String decided) {
    var message =
        new EvalCase(
            id, "Anyone there?", expected, null, null, null, null, false, null, null, null);
    var run =
        new CaseRun(
            decided,
            new Probabilities(Map.of("answer", 0.1, "offer", 0.6, "ignore", 0.3)).toJson(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of("jev-1.16.0"),
            new TokenUsage(500, 0, 0, 0),
            new BigDecimal("0.000021"),
            Duration.ofMillis(120));
    return new CaseResult(message, run, List.of());
  }

  public static Stream<CaseResult> ignored(int count) {
    return IntStream.range(0, count)
        .mapToObj(index -> screened("ignored-" + index, "IGNORE", "IGNORE"));
  }

  public static EvalReport screening(Stream<CaseResult> ignored, CaseResult... others) {
    return new EvalReport(
        "repodesk", "jev-1.16.0", "v1", Stream.concat(ignored, Stream.of(others)).toList());
  }

  public static EvalReport report(CaseResult... results) {
    return new EvalReport("repodesk", "claude-opus-5-5", "v4", List.of(results));
  }

  private static CaseRun run(String outcome, AskedAnswer answer, int sources, ToolCall... lookups) {
    return new CaseRun(
        outcome,
        answer.toJson(),
        IntStream.range(0, sources).boxed().toList(),
        List.of(),
        List.of(lookups),
        List.of(),
        List.of("claude-opus-5-5"),
        new TokenUsage(1000, 100, 0, 0),
        new BigDecimal("0.02"),
        Duration.ZERO);
  }
}
