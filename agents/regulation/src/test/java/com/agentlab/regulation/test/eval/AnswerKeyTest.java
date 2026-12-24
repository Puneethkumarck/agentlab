package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ActFixtures.act;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actWithAStructure;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.datasetOf;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.evalCase;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.keyed;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.nearMiss;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.overReferences;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class AnswerKeyTest {

  @TempDir private Path folder;

  @Test
  void shouldReadAKey() throws IOException {
    // given
    var file = folder.resolve("must-cite.yaml");
    Files.writeString(
        file,
        """
        answers:
          bank:
            kind: second-provision
            decides: true
            must-cite:
              - provision: mica:17(4)
                quote: shall not be subject to
          tax:
            kind: not-found
            outside-act: A tax act
        """);

    // when
    var key = AnswerKey.load(file);

    // then
    assertThat(key.answers())
        .isEqualTo(
            Map.of(
                "bank",
                new KeyedQuestion(
                    Kind.SECOND_PROVISION,
                    true,
                    null,
                    List.of(new MustCite("mica:17(4)", "shall not be subject to"))),
                "tax",
                new KeyedQuestion(Kind.NOT_FOUND, false, "A tax act", List.of())));
  }

  @Test
  void shouldRefuseAFieldItDoesNotKnow() throws IOException {
    // given
    var file = folder.resolve("must-cite.yaml");
    Files.writeString(file, "answers: {bank: {kind: direct, cites: []}}");

    // when / then
    assertThatThrownBy(() -> AnswerKey.load(file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("Cannot read the answer key " + file);
  }

  @Test
  void shouldNameEveryProblemWithTheDataset() {
    // given
    var key =
        new AnswerKey(
            Map.of(
                "good", keyed(Kind.DIRECT, false, "lamps:1"),
                "empty", keyed(Kind.DIRECT, false),
                "cited", keyed(Kind.NOT_FOUND, false, "lamps:1"),
                "wrong-end", keyed(Kind.NOT_FOUND, false),
                "single", keyed(Kind.SECOND_PROVISION, true, "lamps:1"),
                "unmarked", keyed(Kind.SECOND_PROVISION, false, "lamps:1", "lamps:2"),
                "kindless", new KeyedQuestion(null, false, null, List.of()),
                "extra", keyed(Kind.DIRECT, false, "lamps:1")));

    // when
    var problems =
        key.problemsWith(
            datasetOf(
                evalCase("good", "ANSWERED"),
                evalCase("empty", "ANSWERED"),
                evalCase("cited", "NOT_FOUND"),
                evalCase("wrong-end", "ANSWERED"),
                evalCase("single", "ANSWERED"),
                evalCase("unmarked", "ANSWERED"),
                evalCase("kindless", "NOT_FOUND"),
                evalCase("unkeyed", "ANSWERED")));

    // then
    assertThat(problems)
        .containsExactly(
            "case empty: expects an answer, but its key lists no provision",
            "case cited: ends not found, but its key lists a provision",
            "case wrong-end: expects ANSWERED, but its kind is NOT_FOUND",
            "case single: needs a second provision, but its key lists fewer than two",
            "case unmarked: needs a second provision, but is not marked as deciding",
            "case kindless: its key has no kind",
            "case unkeyed has no key",
            "the key holds extra, which is no case");
  }

  @ParameterizedTest
  @CsvSource({"lamps:1(1),lamps:1(1)", "lamps:1(1),lamps:1(1)(a)", "lamps:1(1)(a),lamps:1"})
  void shouldRefuseAProvisionThatHoldsAnotherOfTheSameKey(String one, String other) {
    // given
    var key = new AnswerKey(Map.of("bank", keyed(Kind.SECOND_PROVISION, true, one, other)));

    // when
    var problems = key.problemsWith(datasetOf(evalCase("bank", "ANSWERED")));

    // then
    assertThat(problems)
        .containsExactly("case bank: lists a provision twice, or one that lies inside another");
  }

  @Test
  void shouldRefuseAnOutcomeThatIsNone() {
    // given
    var key = new AnswerKey(Map.of("tax", keyed(Kind.NOT_FOUND, false)));

    // when
    var problems = key.problemsWith(datasetOf(evalCase("tax", "NOTFOUND")));

    // then
    assertThat(problems).containsExactly("case tax: NOTFOUND is no outcome of a graded question");
  }

  @Test
  void shouldNameEveryProvisionTheCorpusDoesNotBear() {
    // given
    var key =
        new AnswerKey(
            Map.of(
                "good",
                keyed(Kind.DIRECT, false, "lamps:1(1)"),
                "missing",
                keyed(Kind.DIRECT, false, "lamps:1(99)"),
                "misquoted",
                new KeyedQuestion(
                    Kind.DIRECT,
                    false,
                    null,
                    List.of(new MustCite("lamps:1", "Text of lamps:1(1)"))),
                "unquoted",
                new KeyedQuestion(
                    Kind.DIRECT, false, null, List.of(new MustCite("lamps:1", " ")))));

    // when
    var problems = key.problemsWith(List.of(act("lamps")));

    // then
    assertThat(problems)
        .containsExactly(
            "case misquoted: lamps:1 does not hold \"Text of lamps:1(1)\"",
            "case missing: the corpus holds no lamps:1(99)",
            "case unquoted: lamps:1 has no quote");
  }

  @Test
  void shouldFindABrokenKeyBeforeAnythingIsPaidFor() {
    // given
    var quoted = List.of(new MustCite("lamps:1", "a quote"));
    var key =
        new AnswerKey(
            Map.of(
                "pattern", new KeyedQuestion(Kind.DIRECT, false, null, quoted, List.of("(open")),
                "quote",
                    new KeyedQuestion(
                        Kind.DIRECT, false, null, List.of(new MustCite("lamps:1", null))),
                "act", new KeyedQuestion(Kind.NOT_FOUND, false, "A tax act", List.of())));

    // when
    var problems =
        key.problemsWith(
            datasetOf(
                evalCase("pattern", "ANSWERED"),
                evalCase("quote", "ANSWERED"),
                evalCase("act", "NOT_FOUND")));

    // then
    assertThat(problems)
        .containsExactly(
            "case pattern: forbids (open, which is no pattern",
            "case quote: lamps:1 has no quote",
            "case act: its outside act has no number");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "lamps:1(99)|Text of lamps:1|the corpus holds no lamps:1(99)",
        "lamps:2|Text of lamps:1|lamps:2 is no point of lamps:1",
        "lamps:1(1)|lamps:1|lamps:1(1) holds the quote, so it needs no mark",
      })
  void shouldRefuseAPointThatIsMarkedWithoutNeed(String point, String quote, String problem) {
    // given
    var cited = new MustCite("lamps:1", quote, List.of(point));
    var key =
        new AnswerKey(Map.of("one", new KeyedQuestion(Kind.DIRECT, false, null, List.of(cited))));

    // when
    var problems = key.problemsWith(List.of(act("lamps")));

    // then
    assertThat(problems).containsExactly("case one: " + problem);
  }

  @Test
  void shouldReadAPathAndASimilarProvision() throws IOException {
    // given
    var file = folder.resolve("must-cite.yaml");
    Files.writeString(
        file,
        """
        answers:
          far:
            kind: two-references
            decides: true
            path: ["lamps:1", "lamps:2", "lamps:3"]
            must-cite:
              - {provision: "lamps:3", quote: Text}
          near:
            kind: near-miss
            similar: ["lamps:4"]
            must-cite:
              - {provision: "lamps:3", quote: Text}
        """);

    // when
    var key = AnswerKey.load(file);

    // then
    assertThat(key.answers())
        .isEqualTo(
            Map.of(
                "far", overReferences("lamps:3", true, "lamps:1", "lamps:2", "lamps:3"),
                "near", nearMiss("lamps:3", "lamps:4")));
  }

  @Test
  void shouldNameEveryProblemOfAPathOrASimilarProvision() {
    // given
    var key =
        new AnswerKey(
            Map.of(
                "far", overReferences("lamps:3", true, "lamps:1", "lamps:2", "lamps:3(1)"),
                "short", overReferences("lamps:3", true, "lamps:1", "lamps:3"),
                "elsewhere", overReferences("lamps:3", true, "lamps:3", "lamps:2", "lamps:1"),
                "unmarked", overReferences("lamps:3", false, "lamps:1", "lamps:2", "lamps:3"),
                "near", nearMiss("lamps:3", "lamps:4"),
                "alone", nearMiss("lamps:3"),
                "same", nearMiss("lamps:3(1)", "lamps:3")));

    // when
    var problems =
        key.problemsWith(
            datasetOf(
                evalCase("far", "ANSWERED"),
                evalCase("short", "ANSWERED"),
                evalCase("elsewhere", "ANSWERED"),
                evalCase("unmarked", "ANSWERED"),
                evalCase("near", "ANSWERED"),
                evalCase("alone", "ANSWERED"),
                evalCase("same", "ANSWERED")));

    // then
    assertThat(problems)
        .containsExactly(
            "case short: its path has fewer than three provisions",
            "case elsewhere: its path does not end at a provision it must cite",
            "case unmarked: leads over two references, but is not marked as deciding",
            "case alone: is a near-miss, but names no similar provision",
            "case same: names a similar provision that overlaps one it must cite");
  }

  @Test
  void shouldFollowALinkOfAPathEitherWay() {
    // given
    var key =
        new AnswerKey(
            Map.of("far", overReferences("cords:1", true, "lamps:1(1)", "bells:1", "cords:1")));

    // when
    var problems =
        key.problemsWith(
            List.of(
                actWithAStructure("lamps", "bells"),
                actWithAStructure("cords", "bells"),
                act("bells")));

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNameEveryLinkAndProvisionTheLawDoesNotHold() {
    // given
    var key =
        new AnswerKey(
            Map.of(
                "broken", overReferences("bells:1", true, "lamps:1", "cords:1", "bells:1"),
                "gone", overReferences("bells:1", true, "lamps:9", "lamps:1", "bells:1"),
                "similar", nearMiss("bells:1", "bells:9")));

    // when
    var problems =
        key.problemsWith(List.of(actWithAStructure("lamps", "bells"), act("bells"), act("cords")));

    // then
    assertThat(problems)
        .containsExactly(
            "case broken: no reference links lamps:1 and cords:1",
            "case broken: no reference links cords:1 and bells:1",
            "case broken: a reference links lamps:1 and bells:1, so the path has a shortcut",
            "case gone: the corpus holds no lamps:9",
            "case gone: no reference links lamps:9 and lamps:1",
            "case similar: the corpus holds no bells:9");
  }

  @Test
  void shouldRefuseAPathThatStaysInsideOneProvision() {
    // given
    var key =
        new AnswerKey(
            Map.of("one", overReferences("bells:1", true, "lamps:1", "lamps:1(1)", "bells:1")));

    // when
    var problems = key.problemsWith(List.of(actWithAStructure("lamps", "bells"), act("bells")));

    // then
    assertThat(problems).contains("case one: its path names lamps:1 and lamps:1(1), which overlap");
  }

  @ParameterizedTest
  @EnumSource(
      value = QuestionSet.class,
      names = {"FIRST", "HARDER"})
  void shouldRefuseASetThatTheKindDecides(QuestionSet set) {
    // given
    var question =
        new KeyedQuestion(
            Kind.DIRECT,
            false,
            null,
            List.of(new MustCite("lamps:1", "Text")),
            List.of(),
            List.of(),
            List.of(),
            set);
    var key = new AnswerKey(Map.of("bank", question));

    // when
    var problems = key.problemsWith(datasetOf(evalCase("bank", "ANSWERED")));

    // then
    assertThat(problems)
        .containsExactly("case bank: names the set %s, which its kind decides".formatted(set));
  }

  @Test
  void shouldRefuseAPathOrASimilarProvisionOfAnotherKind() {
    // given
    var cited = List.of(new MustCite("lamps:3", "Text"));
    var key =
        new AnswerKey(
            Map.of(
                "path",
                    new KeyedQuestion(
                        Kind.DATE, false, null, cited, List.of(), List.of("lamps:3"), List.of()),
                "similar",
                    new KeyedQuestion(
                        Kind.DATE, false, null, cited, List.of(), List.of(), List.of("lamps:4"))));

    // when
    var problems =
        key.problemsWith(datasetOf(evalCase("path", "ANSWERED"), evalCase("similar", "ANSWERED")));

    // then
    assertThat(problems)
        .containsExactly(
            "case path: names a path, but its kind is DATE",
            "case similar: names a similar provision, but its kind is DATE");
  }
}
