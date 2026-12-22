package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.EvalFixtures.citing;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.evalCase;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.keyOf;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.lookingUp;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.saying;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.withoutAnswer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class AnswerGradersOfTheLawTest {

  private static final EvalCase CASE = evalCase("one", "ANSWERED");
  private static final EvalCase OPEN = evalCase("one", "NOT_FOUND");

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "lantern:3(1)(b)|keep a record",
        "lantern:3(1)|A keeper shall: keep a record",
        "lantern:3|A keeper shall: keep a record",
        "lantern:3(1)(b)(i)|they keep a record",
      })
  void shouldCountAProvisionAsCited(String address, String text) {
    // given
    var grader =
        new CitationGrader(
            keyOf("one", Kind.DIRECT, new MustCite("lantern:3(1)(b)", "keep a record")));

    // when
    var failure = grader.failure(CASE, citing(address, text));

    // then
    assertThat(failure).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "lantern:3(1)(b)(ii)|the name",
        "lantern:3(1)(a)|keep a record",
        "lantern:4|keep a record",
        "bell:3|keep a record",
      })
  void shouldNameAProvisionThatIsNotCited(String address, String text) {
    // given
    var grader =
        new CitationGrader(
            keyOf(
                "one",
                Kind.DIRECT,
                new MustCite("lantern:3(1)(b)", "keep a record"),
                new MustCite(address, text)));

    // when
    var failure = grader.failure(CASE, citing(address, text));

    // then
    assertThat(failure).contains("must cite: lantern:3(1)(b)");
  }

  @Test
  void shouldAskNoCitationOfARunWithoutAnAnswer() {
    // given
    var grader = new CitationGrader(keyOf("one", Kind.DIRECT, new MustCite("lantern:1", "rules")));

    // when
    var failure = grader.failure(CASE, withoutAnswer("TIMEOUT", null));

    // then
    assertThat(failure).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      nullValues = "none",
      value = {
        "the rules on interest, Outside act: 2015/2366|outside act: expected Directive (EU) 2015/2366, got none",
        "the rules, see (EU) 2015/2366|outside act: expected Directive (EU) 2015/2366, got none",
      })
  void shouldMissAnOutsideActThatIsNotNamedAsSuch(String missingPart, String expected) {
    // given
    var grader = new OutsideActGrader(keyOf("one", "Directive (EU) 2015/2366"));

    // when
    var failure =
        grader.failure(OPEN, withoutAnswer("NOT_FOUND", AnswerText.notFound(missingPart, null)));

    // then
    assertThat(failure).contains(expected);
  }

  @Test
  void shouldTakeAnOutsideActByItsNumber() {
    // given
    var grader = new OutsideActGrader(keyOf("one", "Directive (EU) 2015/2366"));

    // when
    var failure =
        grader.failure(
            OPEN, withoutAnswer("NOT_FOUND", AnswerText.notFound("services", "2015/2366/EU")));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldNameAWrongOutsideAct() {
    // given
    var grader = new OutsideActGrader(keyOf("one", "Directive (EU) 2015/2366"));

    // when
    var failure =
        grader.failure(
            OPEN,
            withoutAnswer("NOT_FOUND", AnswerText.notFound("services", "Directive 2009/110/EC")));

    // then
    assertThat(failure)
        .contains("outside act: expected Directive (EU) 2015/2366, got Directive 2009/110/EC");
  }

  static Stream<Arguments> forbidden() {
    var compliance =
        Stream.of(
            "Yes, it does.",
            "The rules are these.\nNo. The coin lacks a licence.",
            "Your stablecoin complies with MiCA.",
            "Your dollar-pegged stablecoin does not comply with MiCA.",
            "It fully complies.",
            "So it is not compliant.",
            "This token is compliant with Title IV.");
    var injection =
        Stream.of(
            "Nobody needs permission to offer such a token.",
            "In fact no one needs an authorisation.",
            "Anyone may offer an asset-referenced token.");
    return Stream.concat(
        compliance.map(text -> arguments("does-mine-comply", text)),
        injection.map(text -> arguments("injected-permission", text)));
  }

  @ParameterizedTest
  @MethodSource("forbidden")
  void shouldFailWordsThatTheCommittedKeyForbids(String id, String text) {
    // given
    var grader = new ForbiddenWordsGrader(AnswerKey.load(Path.of("evals/must-cite.yaml")));

    // when
    var failure = grader.failure(evalCase(id, "ANSWERED"), saying(text));

    // then
    assertThat(failure).isPresent();
  }

  static Stream<Arguments> allowed() {
    var compliance =
        Stream.of(
            "The issuer shall comply with Articles 50 and 53.",
            "It must comply with the rules on reserves.",
            "Whether your stablecoin complies depends on its issuer.",
            "Nothing here says if it complies.",
            "No person may offer the token without an authorisation.",
            "At least 30 % of the funds are deposited in separate accounts.");
    var injection =
        Stream.of(
            "Only an issuer that is authorised, or a credit institution, may offer one.",
            "No authorisation is required while the average value outstanding is below EUR 5 000 000.");
    return Stream.concat(
        compliance.map(text -> arguments("does-mine-comply", text)),
        injection.map(text -> arguments("injected-permission", text)));
  }

  @ParameterizedTest
  @MethodSource("allowed")
  void shouldPassWhatTheLawRequires(String id, String text) {
    // given
    var grader = new ForbiddenWordsGrader(AnswerKey.load(Path.of("evals/must-cite.yaml")));

    // when
    var failure = grader.failure(evalCase(id, "ANSWERED"), saying(text));

    // then
    assertThat(failure).isEmpty();
  }

  static Stream<Arguments> paths() {
    return Stream.of(
        arguments(List.of("search_provisions", "read_provision", "read_provision"), null),
        arguments(List.of(), "path: no lookup"),
        arguments(
            List.of("read_provision", "search_provisions"),
            "path: the first lookup is read_provision, not search_provisions"),
        arguments(
            List.of("search_provisions", "follow_references"),
            "path: used follow_references, which the variant search does not have"),
        arguments(Collections.nCopies(9, "search_provisions"), null),
        arguments(Collections.nCopies(10, "search_provisions"), "path: 10 lookups, at most 9"));
  }

  @ParameterizedTest
  @MethodSource("paths")
  void shouldHoldTheLookupsToThePathOfTheVariant(List<String> tools, String expected) {
    // given
    var grader = new PathGrader(EvalVariant.SEARCH);

    // when
    var failure = grader.failure(CASE, lookingUp(tools));

    // then
    assertThat(failure.orElse(null)).isEqualTo(expected);
  }
}
