package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.toMap;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record AnswerKey(Map<String, KeyedQuestion> answers) {

  private static final String NOT_FOUND = "NOT_FOUND";

  private static final YAMLMapper YAML =
      YAMLMapper.builder()
          .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
          .build();

  public AnswerKey {
    answers = Map.copyOf(answers);
  }

  public static AnswerKey load(Path file) {
    try {
      return YAML.readValue(Files.readString(file), AnswerKey.class);
    } catch (IOException | JacksonException failure) {
      throw new IllegalArgumentException(
          "Cannot read the answer key %s: %s".formatted(file, failure.getMessage()), failure);
    }
  }

  public KeyedQuestion of(EvalCase evalCase) {
    return Objects.requireNonNull(
        answers.get(evalCase.id()), () -> "No key for case " + evalCase.id());
  }

  public List<String> problemsWith(EvalDataset dataset) {
    var problems = new ArrayList<String>();
    var left = new TreeSet<>(answers.keySet());
    for (var evalCase : dataset.cases()) {
      left.remove(evalCase.id());
      var answer = answers.get(evalCase.id());
      if (answer == null) {
        problems.add("case %s has no key".formatted(evalCase.id()));
      } else {
        problemOf(evalCase, answer)
            .ifPresent(problem -> problems.add("case %s: %s".formatted(evalCase.id(), problem)));
      }
    }
    left.forEach(id -> problems.add("the key holds %s, which is no case".formatted(id)));
    return List.copyOf(problems);
  }

  public List<String> problemsWith(List<Act> corpus) {
    var texts =
        corpus.stream()
            .flatMap(act -> act.provisions().stream())
            .collect(toMap(provision -> provision.address().toString(), Provision::text));
    var problems = new ArrayList<String>();
    new TreeMap<>(answers)
        .forEach((id, answer) ->
            answer.mustCite().stream()
                .flatMap(cited -> problemOf(cited, texts).stream())
                .map(problem -> "case %s: %s".formatted(id, problem))
                .forEach(problems::add));
    var links = new LawLinks(corpus);
    new TreeMap<>(answers)
        .forEach((id, answer) ->
            links.problemsWith(answer).stream()
                .map(problem -> "case %s: %s".formatted(id, problem))
                .forEach(problems::add));
    return List.copyOf(problems);
  }

  private static Optional<String> problemOf(EvalCase evalCase, KeyedQuestion answer) {
    if (answer.kind() == null) {
      return Optional.of("its key has no kind");
    }
    var answered = evalCase.outcome().equals(CaseRun.ANSWERED);
    if (!answered && !evalCase.outcome().equals(NOT_FOUND)) {
      return Optional.of(evalCase.outcome() + " is no outcome of a graded question");
    }
    if (answered == (answer.kind() == Kind.NOT_FOUND)) {
      return Optional.of(
          "expects %s, but its kind is %s".formatted(evalCase.outcome(), answer.kind()));
    }
    if (answered && answer.mustCite().isEmpty()) {
      return Optional.of("expects an answer, but its key lists no provision");
    }
    if (!answered && !answer.mustCite().isEmpty()) {
      return Optional.of("ends not found, but its key lists a provision");
    }
    if (listsOneInsideAnother(answer.mustCite())) {
      return Optional.of("lists a provision twice, or one that lies inside another");
    }
    if (answer.kind() == Kind.SECOND_PROVISION && problemOfTheSecond(answer).isPresent()) {
      return problemOfTheSecond(answer);
    }
    if (answer.kind() != Kind.TWO_REFERENCES && !answer.path().isEmpty()) {
      return Optional.of("names a path, but its kind is " + answer.kind());
    }
    if (answer.kind() != Kind.NEAR_MISS && !answer.similar().isEmpty()) {
      return Optional.of("names a similar provision, but its kind is " + answer.kind());
    }
    if (answer.set() != null && answer.set() != QuestionSet.JAPAN) {
      return Optional.of("names the set %s, which its kind decides".formatted(answer.set()));
    }
    if (answer.kind() == Kind.TWO_REFERENCES && problemOfThePath(answer).isPresent()) {
      return problemOfThePath(answer);
    }
    if (answer.kind() == Kind.NEAR_MISS && problemOfTheSimilar(answer).isPresent()) {
      return problemOfTheSimilar(answer);
    }
    return Stream.of(brokenPattern(answer), missingQuote(answer), numberlessAct(answer))
        .flatMap(Optional::stream)
        .findFirst();
  }

  private static Optional<String> brokenPattern(KeyedQuestion answer) {
    return answer.forbidden().stream()
        .filter(pattern -> !compiles(pattern))
        .findFirst()
        .map("forbids %s, which is no pattern"::formatted);
  }

  private static boolean compiles(String pattern) {
    try {
      Pattern.compile(pattern);
      return true;
    } catch (PatternSyntaxException broken) {
      return false;
    }
  }

  private static Optional<String> missingQuote(KeyedQuestion answer) {
    return answer.mustCite().stream()
        .filter(cited -> cited.quote() == null || cited.quote().isBlank())
        .findFirst()
        .map(cited -> cited.provision() + " has no quote");
  }

  private static Optional<String> numberlessAct(KeyedQuestion answer) {
    var act = answer.outsideAct();
    return act == null || OutsideActGrader.hasNumber(act)
        ? Optional.empty()
        : Optional.of("its outside act has no number");
  }

  private static boolean listsOneInsideAnother(List<MustCite> cited) {
    var addresses = cited.stream().map(MustCite::provision).map(ProvisionAddress::parse).toList();
    return IntStream.range(0, addresses.size())
        .anyMatch(index ->
            IntStream.range(0, addresses.size())
                .filter(other -> other != index)
                .anyMatch(other -> Places.holds(addresses.get(index), addresses.get(other))));
  }

  private static Optional<String> problemOfTheSecond(KeyedQuestion answer) {
    if (answer.mustCite().size() < 2) {
      return Optional.of("needs a second provision, but its key lists fewer than two");
    }
    return answer.decides()
        ? Optional.empty()
        : Optional.of("needs a second provision, but is not marked as deciding");
  }

  private static Optional<String> problemOfThePath(KeyedQuestion answer) {
    if (answer.path().size() < 3) {
      return Optional.of("its path has fewer than three provisions");
    }
    if (!overlapsOneToCite(answer.path().getLast(), answer)) {
      return Optional.of("its path does not end at a provision it must cite");
    }
    return answer.decides()
        ? Optional.empty()
        : Optional.of("leads over two references, but is not marked as deciding");
  }

  private static Optional<String> problemOfTheSimilar(KeyedQuestion answer) {
    if (answer.similar().isEmpty()) {
      return Optional.of("is a near-miss, but names no similar provision");
    }
    return answer.similar().stream().anyMatch(similar -> overlapsOneToCite(similar, answer))
        ? Optional.of("names a similar provision that overlaps one it must cite")
        : Optional.empty();
  }

  private static boolean overlapsOneToCite(String provision, KeyedQuestion answer) {
    var address = ProvisionAddress.parse(provision);
    return answer.mustCite().stream()
        .map(cited -> ProvisionAddress.parse(cited.provision()))
        .anyMatch(cited -> LawLinks.overlap(address, cited));
  }

  private static Optional<String> problemOf(MustCite cited, Map<String, String> texts) {
    var text = texts.get(cited.provision());
    if (text == null) {
      return Optional.of("the corpus holds no " + cited.provision());
    }
    if (cited.quote() == null || cited.quote().isBlank()) {
      return Optional.of(cited.provision() + " has no quote");
    }
    if (!text.contains(cited.quote())) {
      return Optional.of("%s does not hold \"%s\"".formatted(cited.provision(), cited.quote()));
    }
    return cited.pointsTogether().stream()
        .flatMap(point -> problemOfPoint(point, cited, texts).stream())
        .findFirst();
  }

  private static Optional<String> problemOfPoint(
      String point, MustCite cited, Map<String, String> texts) {
    var provision = cited.provision();
    var text = texts.get(point);
    if (point.equals(provision)
        || !Places.holds(ProvisionAddress.parse(provision), ProvisionAddress.parse(point))) {
      return Optional.of("%s is no point of %s".formatted(point, provision));
    }
    if (text == null) {
      return Optional.of("the corpus holds no " + point);
    }
    return text.contains(Objects.requireNonNull(cited.quote()))
        ? Optional.of("%s holds the quote, so it needs no mark".formatted(point))
        : Optional.empty();
  }
}
