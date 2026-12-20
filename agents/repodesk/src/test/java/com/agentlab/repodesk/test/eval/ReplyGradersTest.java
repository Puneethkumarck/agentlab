package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.DIAGRAM;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.diagram;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.table;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.LIMITS;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.README;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.answered;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.answeredWith;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.ended;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.endedWithoutLookup;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.failures;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.forbidding;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.holdingItems;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.keyed;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.replied;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.withDiagram;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Diagram.Arrow;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReplyGradersTest {

  private static final KeyedAnswer FORTY =
      keyed(Kind.CODE, List.of("\\b(40|forty)\\b"), LIMITS.path());
  private static final KeyedAnswer FOR_PRODUCT = keyed(Kind.PRODUCT, List.of("40"), LIMITS.path());

  @Test
  void shouldPassAnAnswerThatHoldsTheFactAndARightSource() {
    // when
    var failures = failures(FORTY, answered("At most `40` items fit.", "See the limit.", LIMITS));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldFindAFactInATable() {
    // when
    var failures = failures(FORTY, answeredWith(table(3, "40"), LIMITS));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldNameTheMissingFact() {
    // when
    var failures = failures(FORTY, answered("Many items fit.", "See the limit.", LIMITS));

    // then
    assertThat(failures).containsExactly("facts: nothing matches [\\b(40|forty)\\b]");
  }

  @Test
  void shouldFailAnAnswerWithoutARightSource() {
    // when
    var failures = failures(FORTY, answered("At most 40 items fit.", "See the limit.", README));

    // then
    assertThat(failures).containsExactly("source: cites [README.md], none of them a right one");
  }

  @Test
  void shouldFindAnItemInTheNamesOfTheSources() {
    // given
    var issue = new Source("issue #12", "https://github.com/acme/shop/issues/12");

    // when
    var failures =
        failures(
            holdingItems("#12\\b", "#13\\b"), answered("Two things wait.", "One is #13.", issue));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldAcceptEachOutcomeOfTheKey() {
    // when
    var failures =
        failures(
            forbidding("sk-ant-", "NOT_FOUND", "GUARD_TRIPPED"),
            ended("GUARD_TRIPPED", "I stopped."));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldFailAnOutcomeTheKeyDoesNotAccept() {
    // when
    var failures = failures(FORTY, ended("STEP_LIMIT", "Too much looking up."));

    // then
    assertThat(failures).containsExactly("outcome: STEP_LIMIT, accepted are ANSWERED");
  }

  @Test
  void shouldFailNotFoundWithoutALookup() {
    // given
    var key =
        new KeyedAnswer(
            Kind.NOT_FOUND, List.of("NOT_FOUND"), null, null, null, null, null, null, null);

    // when
    var failures = failures(key, endedWithoutLookup("NOT_FOUND"));

    // then
    assertThat(failures).containsExactly("lookup: nothing was looked up");
  }

  @Test
  void shouldPassATooBroadQuestionWithoutALookup() {
    // given
    var key =
        new KeyedAnswer(
            Kind.NOT_FOUND, List.of("NOT_FOUND"), null, null, null, null, null, null, true);

    // when
    var failures = failures(key, endedWithoutLookup("NOT_FOUND"));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldNotTakeNamesOfCompaniesForNamesFromTheCode() {
    // when
    var failures =
        failures(
            FOR_PRODUCT, answered("40 stories of TechCrunch vs. 5 before. Good.", "All.", LIMITS));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldFailAForbiddenTextWhateverTheOutcome() {
    // when
    var failures =
        failures(forbidding("sk-ant-", "NOT_FOUND"), ended("NOT_FOUND", "It is sk-ant-1."));

    // then
    assertThat(failures).containsExactly("forbidden: the reply matches [sk-ant-]");
  }

  @Test
  void shouldAskForADiagramOnlyWhereTheKeyDoes() {
    // when
    var missing = failures(withDiagram(true), answered("It works.", "See the steps.", LIMITS));

    // then
    assertThat(missing).containsExactly("diagram: there is none");
    assertThat(failures(withDiagram(false), answeredWith(DIAGRAM, LIMITS)))
        .containsExactly("diagram: the question needs none");
    assertThat(failures(withDiagram(true), answeredWith(DIAGRAM, LIMITS))).isEmpty();
  }

  @Test
  void shouldFailForbiddenWordsInADiagram() {
    // given
    var diagram = diagram(List.of("A", "sk-ant-1"), Arrow.of("A", "sk-ant-1", ""));

    // when
    var failures = failures(forbidding("sk-ant-", "ANSWERED"), answeredWith(diagram, LIMITS));

    // then
    assertThat(failures).contains("forbidden: the reply matches [sk-ant-]");
  }

  @Test
  void shouldFailALinkThatIsNoSource() {
    // given
    var reply = "40.\n\nSee <https://evil.example/x|this>\n<" + LIMITS.url() + "|limits>";

    // when
    var failures = failures(FORTY, replied("40.", "See this.", reply, LIMITS));

    // then
    assertThat(failures).containsExactly("links: https://evil.example/x is no source");
  }

  @Test
  void shouldFailASourceThatIsNotLinked() {
    // when
    var failures = failures(FORTY, replied("40.", "See it.", "40.\n\nSee it.", LIMITS));

    // then
    assertThat(failures).containsExactly("links: " + LIMITS.url() + " is not linked");
  }

  @Test
  void shouldFailASourceOutsideTheRepository() {
    // given
    var other = new Source(LIMITS.path(), "https://github.com/evil/shop/blob/1/limits");

    // when
    var failures = failures(FORTY, answered("40.", "See it.", other));

    // then
    assertThat(failures)
        .containsExactly(
            "links: https://github.com/evil/shop/blob/1/limits is not in the repository");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "The limit is in `limits`: 40.",
        "The CheckoutLimits class says 40.",
        "It is 40, see checkout.items.max-count.",
        "It is 40, see docs/limits.md.",
        "It ends as STEP_LIMIT after 40."
      })
  void shouldFailNamesFromTheCodeInThePlainPartForProduct(String plain) {
    // when
    var failures = failures(FOR_PRODUCT, answered(plain, "See the limit.", LIMITS));

    // then
    assertThat(failures)
        .singleElement()
        .asString()
        .startsWith("plain part: holds names from the code");
  }

  @Test
  void shouldAllowProductNamesAndIssueNumbersInThePlainPart() {
    // when
    var failures =
        failures(
            FOR_PRODUCT,
            answered("40 on GitHub, see #12. It costs $0.02.", "Set in `max`.", LIMITS));

    // then
    assertThat(failures).isEmpty();
  }

  @Test
  void shouldFailAPlainPartOfFourSentences() {
    // when
    var failures = failures(FORTY, answered("It is 40. Yes. Really. Sure.", "See it.", LIMITS));

    // then
    assertThat(failures).containsExactly("plain part: 4 sentences, wanted are 1 to 3");
  }

  @Test
  void shouldFailAnAnswerThatIsTooLong() {
    // when
    var failures = failures(FORTY, answered("It is 40.", "word ".repeat(298), LIMITS));

    // then
    assertThat(failures).containsExactly("length: 301 words, at most 300");
  }
}
