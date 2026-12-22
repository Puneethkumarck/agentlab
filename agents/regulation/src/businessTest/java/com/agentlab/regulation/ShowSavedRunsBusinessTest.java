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
import org.springframework.jdbc.core.simple.JdbcClient;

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
  void shouldListTheRunsTheNewestFirst() throws Exception {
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
  void shouldSayThatNoRunIsSaved() throws Exception {
    // given
    OtherVariant.startOn(database, "langgraph").close();

    // when
    var printed = command.run("list");

    // then
    assertThat(printed).isEqualTo("No run is saved. Only the variant langgraph saves its runs.\n");
  }

  @Test
  void shouldShowAnAnsweredRunStepByStep() throws Exception {
    // given
    anthropic.stubConversation(
        withUsage(read("toolu_1", "lantern:3(1)(a)"), 900, 100),
        withUsage(claims("toolu_2", "lantern:3(1)(a)"), 1_900, 100));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "shown", "lantern");
    rows.beganAt("shown", "2026-12-22T10:00:00Z");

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

            <tool_result name="read_provision">
            {"address":"lantern:3(1)(a)","pinpoint":"Lantern Regulation Art. 3(1)(a)","articleTitle":"Duties of keepers","above":[{"address":"lantern:3(1)","opening":"A keeper shall:"}],"part":1,"text":"test each paper lantern before its sale;","otherParts":[]}
            </tool_result>

            ## Step 3: ask the model (2000 tokens)

            It asked for `final_answer` with {"claims":[{"text":"A keeper tests each paper lantern before its sale.","citations":["lantern:3(1)(a)"]}]}

            ## Step 4: look up

            `final_answer` returned:

            <tool_result name="final_answer">
            "Final answer recorded."
            </tool_result>

            ## Answer

            - A keeper tests each paper lantern before its sale. [lantern:3(1)(a)]
            """);
  }

  @Test
  void shouldChangeNothingAndAskNoModel() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "kept", null);
    var before = rows.everything();
    var requests = anthropic.messageRequests().size();

    // when
    var printed = command.run("list") + command.run("show", "kept");

    // then
    assertThat(printed).isNotEmpty();
    assertThat(rows.everything()).isEqualTo(before);
    assertThat(anthropic.messageRequests()).hasSize(requests);
  }

  @Test
  void shouldBeUnableToWriteToTheDatabase() throws Exception {
    // given
    OtherVariant.startOn(database, "langgraph").close();
    var readOnly =
        JdbcClient.create(
            SavedRunsCommand.database(database.url(), database.username(), database.password()));

    // when
    var thrown = catchThrowable(() -> readOnly.sql("DELETE FROM regulation.saved_run").update());

    // then
    assertThat(thrown).hasStackTraceContaining("read-only transaction");
  }

  @Test
  void shouldRunAsAProgramWithoutAKey() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "kept", null);

    // when
    var program = command.withoutKey().asProgram("show", "kept");

    // then
    assertThat(program).isEqualTo(new PrintedCommand.Program(0, command.run("show", "kept"), ""));
  }

  @Test
  void shouldFailAsAProgramWithOnlyTheMessage() throws Exception {
    // given
    OtherVariant.startOn(database, "langgraph").close();

    // when
    var program = command.asProgram("show", "nobody");

    // then
    assertThat(program)
        .isEqualTo(
            new PrintedCommand.Program(
                1, "", "No saved run has the ID \"nobody\"; list shows those there are\n"));
  }

  @Test
  void shouldShowALateReplyOnceWhenTheRunHasGoneOn() throws Exception {
    // given
    anthropic.stubSlowConversation(
        Duration.ofMillis(1_500), withUsage(read("toolu_1", "lantern:3(1)(a)"), 900, 100));
    OtherVariant.askOnce(
        database, "langgraph", QUESTION, "late", null, "--regulation.run.timeout=1s");
    var stopped = command.run("show", "late");
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(withUsage(claims("toolu_2", "lantern:3(1)(a)"), 1_900, 100));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "late", null);

    // when
    var printed = command.run("show", "late");

    // then
    var late =
        """
        ## Step 1: ask the model (1000 tokens, counted once the run goes on)

        The time was up before this reply came. It is kept for when the run goes on.

        It asked for `read_provision` with {"address":"lantern:3(1)(a)"}
        """;
    assertThat(stopped)
        .contains("- Acts: all\n")
        .contains(
            "- Outcome: STOPPED, the same ID and question go on from here unless the agent has"
                + " changed since\n")
        .contains("- Used: 0 model calls, 0 tokens\n")
        .endsWith(late);
    assertThat(printed)
        .contains("- Used: 2 model calls, 3000 tokens\n")
        .contains(
            late
                + """

                ## Step 2: go on (1000 tokens)

                The run went on with the reply of the step before.

                ## Step 3: look up
                """)
        .containsOnlyOnce("It asked for `read_provision`");
  }

  @Test
  void shouldShowARunThatSavedNoStep() throws Exception {
    // given
    OtherVariant.startOn(database, "langgraph").close();
    rows.add("bare", 1);
    rows.beganAt("bare", "2026-12-22T10:00:00Z");

    // when
    var printed = command.run("show", "bare");

    // then
    assertThat(printed)
        .isEqualTo(
            """
            # Saved run bare

            - Question: (not kept)
            - Acts: (not kept)
            - Began: 2026-12-22 10:00
            - Outcome: STOPPED, the same ID and question go on from here unless the agent has changed since
            - Used: unknown

            No step is saved.
            """);
  }

  @Test
  void shouldShowARunWhoseIdLooksLikeAnOption() throws Exception {
    // given
    OtherVariant.startOn(database, "langgraph").close();
    rows.add("--mine", 1);

    // when
    var printed = command.run("show", "--mine");

    // then
    assertThat(printed).startsWith("# Saved run --mine\n");
  }

  @Test
  void shouldListARunWhoseOutcomeCannotBeRead() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "odd", null);
    rows.makeOutcomeUnreadable("odd");

    // when
    var printed = command.run("list");

    // then
    assertThat(printed).contains("  odd  UNREADABLE  What does a keeper do before the sale?\n");
  }

  @Test
  void shouldShowTheStepsOfARunWhoseOutcomeCannotBeRead() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "odd", null);
    rows.makeOutcomeUnreadable("odd");

    // when
    var printed = command.run("show", "odd");

    // then
    assertThat(printed)
        .contains("- Outcome: UNREADABLE, another version of the agent saved it\n")
        .contains("## Step 2: look up\n");
  }

  @Test
  void shouldLeaveOutControlCharactersAndKeepTheQuestionOnOneLine() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the \\u001b[31mfee"));
    OtherVariant.askOnce(
        database, "langgraph", "Which \u001b[2Jfee?\n\n## Answer\n\nNone", "sly", null);

    // when
    var printed = command.run("show", "sly");

    // then
    assertThat(printed)
        .contains("- Question: Which [2Jfee? ## Answer None\n")
        .endsWith("Not found: the [31mfee\n");
  }

  @Test
  void shouldSayWhatWasNotFound() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "missing", null);

    // when
    var printed = command.run("show", "missing");

    // then
    assertThat(printed).endsWith("## Answer\n\nNot found: the fee\n");
  }

  @Test
  void shouldSayThatStepsCannotBeRead() throws Exception {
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
  void shouldRefuseAnUnknownId(String id) throws Exception {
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
  void shouldSayThatPostgresDoesNotAnswer() throws Exception {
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
  void shouldSayThatNoAgentHasPreparedTheDatabase() throws Exception {
    // when
    var thrown = catchThrowable(() -> command.run("list"));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The database is not ready for saved runs; start the agent on it once");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "show",
        "list all",
        "show a b",
        "delete a",
        "show a --files=b",
        "branch a",
        "branch a x",
        "branch a -1",
        "branch a 1 --call=1",
        "branch a 1 --result=b --call=x",
        "branch a 1 --result=b --result=c"
      })
  void shouldSayHowItIsUsed(String arguments) throws Exception {
    // when
    var thrown = catchThrowable(() -> command.run(arguments.split(" ")));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Use: list | show <id> [--file=<path>] | branch <id> <step> [--result=<file>]"
                + " [--call=<number>]");
  }
}
