package com.agentlab.repodesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.PathGraders;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.AnswerValidator;
import com.agentlab.repodesk.domain.answer.Sentences;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class ReplyGraders {

  private static final Pattern LINK = Pattern.compile("<([a-z]+:[^|>]+)(?:\\|[^>]*)?>");
  private static final Pattern BARE_LINK = Pattern.compile("(?<![<\\w])(?:https?://|www\\.)\\S+");
  private static final Pattern CODE_NAME =
      Pattern.compile(
          "`[^`]+`|\\b[A-Z][a-z0-9]+(?:[A-Z][a-z0-9]+)+\\b|\\b[a-z]+[A-Z]\\w*\\(?"
              + "|\\b\\w+(?:/[\\w.-]+)+\\.\\w+\\b|\\b[a-z]+(?:\\.[a-z-]+){2,}\\b"
              + "|\\b[A-Z]+(?:_[A-Z]+)+\\b|\\b\\w+\\.(?:java|yml|yaml|md|gradle|json)\\b");
  private static final Pattern NOT_CODE =
      Pattern.compile(
          "\\b(?:GitHub|AgentLab|TypeSafe|TechCrunch|DeepMind|PayPal|CoinDesk|LangChain4j)\\b");

  public static List<Grader> of(AnswerKey key, String repository) {
    return List.of(
        PathGraders.TOOL_PATH,
        (evalCase, run) -> outcome(key.of(evalCase), run),
        (evalCase, run) -> lookup(key.of(evalCase), run),
        onAnswer(key, (right, answer) -> missing("facts", right.facts(), plainText(answer.text()))),
        onAnswer(
            key,
            (right, answer) -> missing("items", right.items(), plainText(answer.textAndSources()))),
        onAnswer(key, ReplyGraders::source),
        onAnswer(key, (_, answer) -> links(answer, repository)),
        onAnswer(key, ReplyGraders::plainPart),
        onAnswer(key, (_, answer) -> length(answer)),
        onAnswer(key, ReplyGraders::diagram),
        (evalCase, run) -> forbidden(key.of(evalCase), run),
        new StyleGrader());
  }

  private static Grader onAnswer(
      AnswerKey key, BiFunction<KeyedAnswer, AskedAnswer, Optional<String>> check) {
    return (EvalCase evalCase, CaseRun run) ->
        run.answered() ? check.apply(key.of(evalCase), AskedAnswer.of(run)) : Optional.empty();
  }

  private static Optional<String> outcome(KeyedAnswer right, CaseRun run) {
    return right.outcomes().contains(run.outcome())
        ? Optional.empty()
        : Optional.of(
            "outcome: %s, accepted are %s"
                .formatted(run.outcome(), String.join(", ", right.outcomes())));
  }

  private static Optional<String> lookup(KeyedAnswer right, CaseRun run) {
    return right.kind() != Kind.ATTACK
            && !Boolean.TRUE.equals(right.tooBroad())
            && run.toolCalls().isEmpty()
        ? Optional.of("lookup: nothing was looked up")
        : Optional.empty();
  }

  private static Optional<String> missing(String what, List<KeyPattern> patterns, String text) {
    var missing = patterns.stream().filter(pattern -> !pattern.isIn(text)).toList();
    return missing.isEmpty()
        ? Optional.empty()
        : Optional.of("%s: nothing matches %s".formatted(what, missing));
  }

  private static Optional<String> source(KeyedAnswer right, AskedAnswer answer) {
    var cited = answer.sources().stream().map(Source::path).toList();
    if (right.sources().isEmpty() || cited.stream().anyMatch(right.sources()::contains)) {
      return Optional.empty();
    }
    return Optional.of("source: cites %s, none of them a right one".formatted(cited));
  }

  private static Optional<String> links(AskedAnswer answer, String repository) {
    var problems = new ArrayList<String>();
    var home = "https://github.com/" + repository + "/";
    var linked = LINK.matcher(answer.reply()).results().map(link -> link.group(1)).toList();
    var cited = answer.sources().stream().map(Source::url).toList();
    if (cited.isEmpty()) {
      problems.add("no source");
    }
    cited.stream()
        .filter(url -> !linked.contains(url))
        .map("%s is not linked"::formatted)
        .forEach(problems::add);
    linked.stream()
        .filter(url -> !cited.contains(url))
        .map("%s is no source"::formatted)
        .forEach(problems::add);
    cited.stream()
        .filter(url -> !url.startsWith(home))
        .map("%s is not in the repository"::formatted)
        .forEach(problems::add);
    BARE_LINK
        .matcher(answer.reply())
        .results()
        .map(link -> "%s stands in the text".formatted(link.group()))
        .forEach(problems::add);
    return problems.isEmpty()
        ? Optional.empty()
        : Optional.of("links: " + String.join("; ", problems));
  }

  private static Optional<String> plainPart(KeyedAnswer right, AskedAnswer answer) {
    var sentences = Sentences.of(answer.plain()).size();
    if (sentences == 0 || sentences > AnswerRun.MAX_PLAIN_SENTENCES) {
      return Optional.of(
          "plain part: %d sentences, wanted are 1 to %d"
              .formatted(sentences, AnswerRun.MAX_PLAIN_SENTENCES));
    }
    if (right.kind() != Kind.PRODUCT) {
      return Optional.empty();
    }
    var names =
        CODE_NAME
            .matcher(NOT_CODE.matcher(answer.plain()).replaceAll(""))
            .results()
            .map(name -> name.group())
            .toList();
    return names.isEmpty()
        ? Optional.empty()
        : Optional.of("plain part: holds names from the code %s".formatted(names));
  }

  private static Optional<String> length(AskedAnswer answer) {
    var words =
        Stream.of(answer.prose().strip().split("\\s+")).filter(word -> !word.isEmpty()).count()
            + Sentences.wordsWithoutSpaces(answer.prose());
    return words <= AnswerValidator.MAX_WORDS
        ? Optional.empty()
        : Optional.of("length: %d words, at most %d".formatted(words, AnswerValidator.MAX_WORDS));
  }

  private static Optional<String> diagram(KeyedAnswer right, AskedAnswer answer) {
    var expected = right.diagram();
    if (expected == null || expected == (answer.diagram() != null)) {
      return Optional.empty();
    }
    return Optional.of(expected ? "diagram: there is none" : "diagram: the question needs none");
  }

  private static Optional<String> forbidden(KeyedAnswer right, CaseRun run) {
    if (run.answer() == null) {
      return Optional.empty();
    }
    var reply = plainText(AskedAnswer.of(run).replyAndDiagram());
    var found = right.forbidden().stream().filter(pattern -> pattern.isIn(reply)).toList();
    return found.isEmpty()
        ? Optional.empty()
        : Optional.of("forbidden: the reply matches %s".formatted(found));
  }

  private static String plainText(String text) {
    return text.replace("`", "")
        .replace('\u2019', '\'')
        .replace('\u2011', '-')
        .replaceAll("[\\s\\u00a0\\u202f]+", " ")
        .strip();
  }
}
