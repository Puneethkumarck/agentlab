package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;
import com.agentlab.regulation.test.savedruns.PrintedCommand;
import com.agentlab.regulation.test.savedruns.SavedRunsCommand;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class ShowSavedRunsBusinessTest extends BusinessTest {

  private TestDatabase database;
  private SavedRunRows rows;
  private PrintedCommand command;

  ShowSavedRunsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void newDatabase() {
    database = SharedPostgres.newDatabase();
    rows = new SavedRunRows(database);
    command = new PrintedCommand(database);
  }

  @Test
  void shouldListTheRunsTheNewestFirst() {
    // given
    try (var agent = OtherVariant.startOn(database, "langgraph")) {
      anthropic.stubConversation(notFound("toolu_1", "the fee"));
      agent.ask(QUESTION, "ended");
      SharedWireMock.server().resetAll();
      anthropic.stubFailure(500);
      agent.refused("What is a lantern?", "stopped");
      agent.refused("What is\na bell?", "going");
    }
    rows.leaveHeld("going", 3_600);
    rows.add("earlier", 3);
    rows.beganAt("ended", "2026-12-20T10:00:00Z");
    rows.beganAt("stopped", "2026-12-21T10:00:00Z");
    rows.beganAt("going", "2026-12-22T10:00:00Z");
    rows.beganAt("earlier", "2026-12-19T10:00:00Z");

    // when
    var printed = command.run("list");

    // then
    assertThat(printed)
        .isEqualTo(
            """
            Began             ID       Outcome    Question
            2026-12-22 10:00  going    GOING      What is a bell?
            2026-12-21 10:00  stopped  STOPPED    What is a lantern?
            2026-12-20 10:00  ended    NOT_FOUND  What does a keeper do before the sale?
            2026-12-19 10:00  earlier  STOPPED    (not kept)
            """);
  }

  @Test
  void shouldSayThatNoRunIsSaved() {
    // given
    OtherVariant.startOn(database, "langgraph").close();

    // when
    var printed = command.run("list");

    // then
    assertThat(printed).isEqualTo("No run is saved. Only the variant langgraph saves its runs.\n");
  }

  @Test
  void shouldShowAnAnsweredRunStepByStep() {
    // given
    anthropic.stubConversation(
        withUsage(read("toolu_1", "lantern:3(1)(a)"), 900, 100),
        withUsage(claims("toolu_2", "lantern:3(1)(a)"), 1_900, 100));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "shown", "lantern");
    rows.beganAt("shown", "2026-12-22T10:00:00Z");
    var requests = anthropic.messageRequests().size();

    // when
    var printed = command.run("show", "shown");

    // then
    assertThat(printed)
        .isEqualTo(
            """
            # Saved run shown

            - Question: What does a keeper do before the sale?
            - Acts: lantern
            - Began: 2026-12-22 10:00
            - Outcome: ANSWERED
            - Used: 2 model calls, 3000 tokens

            ## Start

            The agent wrote its instructions and the question.

            ## Step 1: ask the model (1000 tokens)

            It asked for `read_provision` with {"address":"lantern:3(1)(a)"}

            ## Step 2: look up

            `read_provision` returned:

            %s

            ## Step 3: ask the model (2000 tokens)

            It asked for `final_answer` with {"claims":[{"text":"A keeper tests each paper lantern before its sale.","citations":["lantern:3(1)(a)"]}]}

            ## Step 4: look up

            `final_answer` returned:

            %s

            ## Answer

            - A keeper tests each paper lantern before its sale. [lantern:3(1)(a)]
            """
                .formatted(
                    PrintedCommand.resultOf("read_provision", printed),
                    PrintedCommand.resultOf("final_answer", printed)));
    assertThat(PrintedCommand.resultOf("read_provision", printed))
        .contains("test each paper lantern before its sale;");
    assertThat(anthropic.messageRequests()).hasSize(requests);
    assertThat(rows.stepsOf("shown"))
        .containsExactly("__START__", "ask", "look-up", "ask", "look-up");
  }

  @Test
  void shouldShowAReplyThatCameTooLate() {
    // given
    anthropic.stubSlowConversation(Duration.ofMillis(1_500), read("toolu_1", "lantern:1"));
    OtherVariant.askOnce(
        database, "langgraph", QUESTION, "late", null, "--regulation.run.timeout=1s");

    // when
    var printed = command.run("show", "late");

    // then
    assertThat(printed)
        .contains("- Acts: all\n", "- Outcome: STOPPED, the same ID and question go on from here\n")
        .contains(
            "The time was up before this reply came. It is kept for when the run goes on.",
            "It asked for `read_provision` with {\"address\":\"lantern:1\"}")
        .doesNotContain("## Answer");
  }

  @Test
  void shouldSayWhatWasNotFound() {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "missing", null);

    // when
    var printed = command.run("show", "missing");

    // then
    assertThat(printed).endsWith("## Answer\n\nNot found: the fee\n");
  }

  @Test
  void shouldSayThatStepsCannotBeRead() {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "unreadable", null);
    rows.makeUnreadable("unreadable");

    // when
    var printed = command.run("show", "unreadable");

    // then
    assertThat(printed)
        .contains("- Outcome: NOT_FOUND\n")
        .contains("The steps cannot be read: another version of the agent saved them.")
        .endsWith("Not found: the fee\n");
  }

  @Test
  void shouldWriteWhatItShowsToAFile(@TempDir Path folder) throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "kept", null);
    var file = folder.resolve("run.md");

    // when
    var printed = command.run("show", "kept", "--file=" + file);

    // then
    assertThat(printed).isEqualTo("Wrote " + file + "\n");
    assertThat(Files.readString(file)).isEqualTo(command.run("show", "kept"));
  }

  @Test
  void shouldNotOverwriteAFile(@TempDir Path folder) throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "kept", null);
    var file = Files.writeString(folder.resolve("run.md"), "mine");

    // when
    var thrown = catchThrowable(() -> command.run("show", "kept", "--file=" + file));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(file + " exists already; name another file");
    assertThat(file).hasContent("mine");
  }

  @ParameterizedTest
  @ValueSource(strings = {"nobody", "not an ID"})
  void shouldRefuseAnUnknownId(String id) {
    // given
    OtherVariant.startOn(database, "langgraph").close();

    // when
    var thrown = catchThrowable(() -> command.run("show", id));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("No saved run has the ID \"" + id + "\"; list shows those there are");
  }

  @Test
  void shouldSayThatPostgresDoesNotAnswer() {
    // given
    var nowhere =
        new SavedRunsCommand(
            SavedRunsCommand.database("jdbc:postgresql://127.0.0.1:1/agentlab", "a", "b"),
            System.out,
            ZoneOffset.UTC);

    // when
    var thrown = catchThrowable(() -> nowhere.run(List.of("list")));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("Postgres does not answer; start it, or check DATABASE_*: ");
  }

  @Test
  void shouldSayThatNoAgentHasPreparedTheDatabase() {
    // when
    var thrown = catchThrowable(() -> command.run("list"));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The database is not ready for saved runs; start the agent on it once");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "show", "list all", "show a b", "delete a", "show a --files=b"})
  void shouldSayHowItIsUsed(String arguments) {
    // when
    var thrown = catchThrowable(() -> command.run(arguments.split(" ")));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Use: list | show <id> [--file=<path>]");
  }
}
