package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.EvalFixtures.datasetOf;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.evalCase;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.forbidding;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.keyed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.test.eval.KeyedAnswer.Author;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Earlier;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnswerKeyTest {

  @TempDir private Path folder;

  @Test
  void shouldReadAKey() throws IOException {
    // given
    var file = folder.resolve("key.yaml");
    Files.writeString(
        file,
        """
        answers:
          "1":
            kind: not-found
            outcomes: [NOT_FOUND]
            thread: [{from: agent, text: Hello}]
            facts: [\\b40\\b]
        """);

    // when
    var key = AnswerKey.load(file);

    // then
    assertThat(key.answers())
        .isEqualTo(
            Map.of(
                "1",
                new KeyedAnswer(
                    Kind.NOT_FOUND,
                    List.of("NOT_FOUND"),
                    List.of(new KeyPattern("\\b40\\b")),
                    null,
                    null,
                    null,
                    List.of(new Earlier(Author.AGENT, "Hello")),
                    null,
                    null)));
  }

  @Test
  void shouldRefuseAPatternThatIsNone() throws IOException {
    // given
    var file = folder.resolve("key.yaml");
    Files.writeString(file, "answers: {\"1\": {kind: code, facts: [\"(40\"]}}");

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
                "empty", keyed(Kind.CODE, List.of()),
                "refused", forbidding("x", "NOT_FOUND"),
                "kindless", keyed(null, List.of("40"), "README.md"),
                "extra", keyed(Kind.CODE, List.of("40"), "README.md")));

    // when
    var problems =
        key.problemsWith(
            datasetOf(
                evalCase("empty"), evalCase("refused"), evalCase("kindless"), evalCase("unkeyed")));

    // then
    assertThat(problems)
        .containsExactly(
            "case empty: may be answered, but its key holds no fact and no item",
            "case empty: expects an answer, but its key names no right source",
            "case refused: expects ANSWERED, which its key does not accept",
            "case refused: expects an answer, but its key names no right source",
            "case kindless: its key has no kind",
            "case unkeyed has no key",
            "the key holds extra, which is no case");
  }
}
