package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.inOneReply;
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

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class BranchSavedRunBusinessTest extends BusinessTest {

  private static final String CHANGED = "A keeper may sell each lantern untested.";
  private static final String COSTS =
      "This calls the paid model, within the limits of one question.\n\n";

  @TempDir private Path folder;
  private TestDatabase database;
  private SavedRunRows rows;
  private PrintedCommand command;
  private String changed;

  BranchSavedRunBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void saveARun() throws Exception {
    changed = Files.writeString(folder.resolve("changed.txt"), CHANGED).toString();
    database = SharedPostgres.newDatabase();
    rows = new SavedRunRows(database);
    command = new PrintedCommand(database);
    anthropic.stubConversation(
        withThinking(
            withUsage(read("toolu_1", "lantern:3(1)(a)"), 900, 100), "I read it.", "c2lnLTE="),
        withUsage(claims("toolu_2", "lantern:3(1)(a)"), 1_900, 100));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "first", null);
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldGoOnFromALookupAsItWas() throws Exception {
    // given
    anthropic.stubConversation(withUsage(notFound("toolu_3", "the fee"), 1_900, 100));

    // when
    var printed = command.run("branch", "first", "2");

    // then
    assertThat(printed)
        .startsWith(COSTS + "# Saved run ")
        .contains("- Question: " + QUESTION + "\n")
        .contains("- Branch of: first, step 2\n")
        .contains("- Outcome: NOT_FOUND\n")
        .contains("- Used: 2 model calls, 3000 tokens\n")
        .contains(
            """
            ## Start

            The run went on from step 2 of first, with all that run had done up to there.

            ## Step 1: ask the model (2000 tokens)
            """)
        .endsWith("Not found: the fee\n");
    assertThat(anthropic.messageRequests())
        .singleElement()
        .satisfies(request ->
            assertThat(request.get("messages").toString())
                .contains("c2lnLTE=", "test each paper lantern before its sale;"));
  }

  @Test
  void shouldRunTheLookupsAgainWhenItGoesOnFromTheReplyThatAskedForThem() throws Exception {
    // given
    anthropic.stubConversation(claims("toolu_3", "lantern:3(1)(a)"));

    // when
    var printed = command.run("branch", "first", "1");

    // then
    assertThat(printed)
        .contains("- Outcome: ANSWERED\n")
        .contains("## Step 1: look up\n\n`read_provision` returned:\n");
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldGoOnFromTheStart() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_3", "the fee"));

    // when
    var printed = command.run("branch", "first", "0");

    // then
    assertThat(printed)
        .contains("- Branch of: first, step 0\n", "- Used: 1 model calls,")
        .endsWith("Not found: the fee\n");
  }

  @Test
  void shouldLeaveTheOriginalAsItWas() throws Exception {
    // given
    var before = rows.everythingOf("first");
    anthropic.stubConversation(notFound("toolu_3", "the fee"));

    // when
    command.run("branch", "first", "2", "--result=" + changed);

    // then
    assertThat(rows.everythingOf("first")).isEqualTo(before);
    assertThat(rows.runs()).isEqualTo(2);
  }

  @Test
  void shouldRefuseToCiteTheProvisionWhoseTextWasChanged() throws Exception {
    // given
    anthropic.stubConversation(
        claims("toolu_3", "lantern:3(1)(a)"), notFound("toolu_4", "the test"));

    // when
    var printed = command.run("branch", "first", "2", "--result=" + changed);

    // then
    assertThat(printed)
        .contains("- Branch of: first, step 2, with a changed result\n")
        .contains(
            """
            ## Step 1: look up

            `read_provision` returned, changed for this branch:

            <tool_result name="read_provision">
            A keeper may sell each lantern untested.
            </tool_result>
            """)
        .contains("lantern:3(1)(a), which this run did not give you in full before the answer")
        .endsWith("Not found: the test\n");
    assertThat(anthropic.messageRequests().getFirst().get("messages").toString())
        .contains(CHANGED)
        .doesNotContain("test each paper lantern before its sale;");
  }

  @Test
  void shouldCiteTheChangedProvisionOnceTheBranchHasReadIt() throws Exception {
    // given
    anthropic.stubConversation(
        read("toolu_3", "lantern:3(1)(a)"), claims("toolu_4", "lantern:3(1)(a)"));

    // when
    var printed = command.run("branch", "first", "2", "--result=" + changed);

    // then
    assertThat(printed)
        .contains("- Outcome: ANSWERED\n")
        .containsOnlyOnce("returned, changed for this branch:");
  }

  @Test
  void shouldChangeOneOfTwoLookupsAndKeepWhatTheOtherGave() throws Exception {
    // given
    anthropic.stubConversation(
        inOneReply(read("toolu_1", "lantern:3(1)(a)"), read("toolu_2", "lantern:1")),
        notFound("toolu_3", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "two", null);
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(claims("toolu_4", "lantern:1"));

    // when
    var printed = command.run("branch", "two", "2", "--call=1", "--result=" + changed);

    // then
    assertThat(printed).contains("- Outcome: ANSWERED\n").endsWith(" [lantern:1]\n");
    assertThat(anthropic.messageRequests().getFirst().get("messages").get(2).toString())
        .containsSubsequence("toolu_1", CHANGED, "toolu_2", "lantern:1");
  }

  @Test
  void shouldAskWhichOfTwoLookupsToChange() throws Exception {
    // given
    anthropic.stubConversation(
        inOneReply(read("toolu_1", "lantern:3(1)(a)"), read("toolu_2", "lantern:1")),
        notFound("toolu_3", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "two", null);
    SharedWireMock.server().resetAll();
    var result = "--result=" + changed;

    // when
    var thrown = catchThrowable(() -> command.run("branch", "two", "2", result));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Step 2 holds these lookups: 1 read_provision, 2 read_provision; choose one by its number");
  }

  @Test
  void shouldStopABranchAtTheStepLimitOfARun() throws Exception {
    // given
    anthropic.stubConversation(read("toolu_3", "lantern:1"), read("toolu_4", "lantern:2"));

    // when
    var printed = command.with("--regulation.run.max-steps=2").run("branch", "first", "2");

    // then
    assertThat(printed).contains("- Outcome: STEP_LIMIT\n", "- Used: 2 model calls,");
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldBranchFromABranchWithItsChangedResult() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_3", "the test"));
    var branch = PrintedCommand.idOf(command.run("branch", "first", "2", "--result=" + changed));
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(notFound("toolu_4", "the lamp"));

    // when
    var printed = command.run("branch", branch, "1");

    // then
    assertThat(printed)
        .contains("- Branch of: " + branch + ", step 1, with a changed result\n")
        .endsWith("Not found: the lamp\n");
    assertThat(anthropic.messageRequests().getFirst().get("messages").toString()).contains(CHANGED);
  }

  @Test
  void shouldGiveTheChangedResultAgainWhenABranchStartsAtTheReplyThatAskedForIt() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_3", "the test"));
    var branch = PrintedCommand.idOf(command.run("branch", "first", "2", "--result=" + changed));
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(notFound("toolu_4", "the lamp"));

    // when
    var printed = command.run("branch", branch, "0");

    // then
    assertThat(printed)
        .contains("- Branch of: " + branch + ", step 0, with a changed result\n")
        .containsOnlyOnce("returned, changed for this branch:");
    assertThat(anthropic.messageRequests().getFirst().get("messages").toString())
        .contains(CHANGED)
        .doesNotContain("test each paper lantern before its sale;");
  }

  @Test
  void shouldStopABranchThatRepeatsTheLookupItsChangedOriginalMadeLast() throws Exception {
    // given
    anthropic.stubConversation(read("toolu_3", "lantern:1"), notFound("toolu_4", "the test"));
    var branch = PrintedCommand.idOf(command.run("branch", "first", "2", "--result=" + changed));
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(read("toolu_5", "lantern:1"), notFound("toolu_6", "the test"));

    // when
    var printed = command.run("branch", branch, "2");

    // then
    assertThat(printed).contains("- Outcome: STAGNATED\n");
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldCiteWhatTheOriginalHadReadWhenItGoesOnAsItWas() throws Exception {
    // given
    anthropic.stubConversation(claims("toolu_3", "lantern:3(1)(a)"));

    // when
    var printed = command.run("branch", "first", "2");

    // then
    assertThat(printed).contains("- Outcome: ANSWERED\n").endsWith(" [lantern:3(1)(a)]\n");
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldEndABranchThatCitesTheChangedProvisionTwice() throws Exception {
    // given
    anthropic.stubConversation(
        claims("toolu_3", "lantern:3(1)(a)"), claims("toolu_4", "lantern:3(1)(a)"));

    // when
    var printed = command.run("branch", "first", "2", "--result=" + changed);

    // then
    assertThat(printed).contains("- Outcome: INVALID_ANSWER\n");
  }

  @Test
  void shouldTakeAResultCopiedFromWhatShowPrints() throws Exception {
    // given
    var copied =
        """
        <tool_result name="read_provision">
        A keeper may sell &lt;any&gt; lantern &amp; lamp.
        </tool_result>
        """;
    var file = Files.writeString(folder.resolve("copied.txt"), copied);
    anthropic.stubConversation(notFound("toolu_3", "the test"));

    // when
    var printed = command.run("branch", "first", "2", "--result=" + file);

    // then
    assertThat(printed).contains("returned, changed for this branch:\n\n" + copied);
  }

  @Test
  void shouldRefuseAResultLongerThanALookupMayGive() throws Exception {
    // given
    var file = Files.writeString(folder.resolve("long.txt"), "a".repeat(4_001));

    // when
    var thrown = catchThrowable(() -> command.run("branch", "first", "2", "--result=" + file));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The changed result has 4001 characters; a lookup gives at most 4000");
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(rows.runs()).isOne();
  }

  @Test
  void shouldSayThatAStepWithOnlyARefusedAnswerIsNoLookup() throws Exception {
    // given
    anthropic.stubConversation(claims("toolu_3", "lantern:1"), notFound("toolu_4", "the fee"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "repaired", null);
    SharedWireMock.server().resetAll();

    // when
    var thrown =
        catchThrowable(() -> command.run("branch", "repaired", "2", "--result=" + changed));

    // then
    assertThat(thrown).hasMessage("Step 2 is no lookup, so it has no result to change");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldRefuseARunWhoseStepsCannotBeRead() {
    // given
    rows.makeUnreadable("first");

    // when
    var thrown = catchThrowable(() -> command.run("branch", "first", "2"));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The steps of run first cannot be read: another version of the agent saved them");
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(rows.runs()).isOne();
  }

  @Test
  void shouldRefuseTheIdOfABranchInTheApi() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_3", "the fee"));
    var branch = PrintedCommand.idOf(command.run("branch", "first", "2"));
    SharedWireMock.server().resetAll();
    try (var agent = OtherVariant.startOn(database, "langgraph")) {

      // when
      var response = agent.refused(QUESTION, branch);

      // then
      assertThat(response.getStatusCode().value()).isEqualTo(409);
      assertThat(response.getBody().code()).isEqualTo("AGL-REG-0201");
      assertThat(anthropic.messageRequests()).isEmpty();
    }
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "5| |Run first has no step 5; its steps are 0 to 4",
        "4| |Run first ended with step 4; branch from an earlier one",
        "1|1|Step 1 is no lookup, so it has no result to change",
        "0|1|Step 0 is no lookup, so it has no result to change",
        "2|2|Step 2 holds these lookups: 1 read_provision; choose one by its number"
      })
  void shouldRefuseAStepItCannotGoOnFrom(String step, Integer call, String message)
      throws Exception {
    // given
    var arguments =
        call == null
            ? new String[] {"branch", "first", step}
            : new String[] {"branch", "first", step, "--call=" + call, "--result=" + changed};

    // when
    var thrown = catchThrowable(() -> command.run(arguments));

    // then
    assertThat(thrown).isInstanceOf(IllegalArgumentException.class).hasMessage(message);
    assertThat(rows.runs()).isOne();
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldRefuseARunSavedByOtherVersions() {
    // given
    rows.sayVersions("first", "another-model");

    // when
    var thrown = catchThrowable(() -> command.run("branch", "first", "2"));

    // then
    assertThat(thrown)
        .hasMessage(
            "Run first was saved with other models, another prompt or another corpus; ask its"
                + " question again to branch from it");
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(rows.runs()).isOne();
  }

  @Test
  void shouldRefuseARunWhoseQuestionWasNotKept() {
    // given
    rows.forgetTheQuestion("first");

    // when
    var thrown = catchThrowable(() -> command.run("branch", "first", "2"));

    // then
    assertThat(thrown).hasMessage("Run first was saved without its question");
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(rows.runs()).isOne();
  }

  @Test
  void shouldRefuseARunThatIsStillGoing() {
    // given
    rows.leaveHeld("first", 3_600);

    // when
    var thrown = catchThrowable(() -> command.run("branch", "first", "2"));

    // then
    assertThat(thrown).hasMessage("Run first is still going; branch once it has ended");
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(rows.runs()).isOne();
  }

  @Test
  void shouldRefuseAnUnknownRun() {
    // when
    var thrown = catchThrowable(() -> command.run("branch", "nobody", "2"));

    // then
    assertThat(thrown).hasMessage("No saved run has the ID \"nobody\"; list shows those there are");
  }

  @Test
  void shouldBranchFromARunOlderThanTheTimeToKeep() throws Exception {
    // given
    rows.beganAt("first", "2026-01-01T10:00:00Z");
    anthropic.stubConversation(notFound("toolu_3", "the fee"));

    // when
    var printed = command.run("branch", "first", "2");

    // then
    assertThat(printed).endsWith("Not found: the fee\n");
    assertThat(rows.runs()).isEqualTo(2);
  }

  @Test
  void shouldSayWhichBranchBrokeOffWhenNoModelAnswers() throws Exception {
    // given
    anthropic.stubFailure(500);

    // when
    var thrown = catchThrowable(() -> command.run("branch", "first", "2"));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(" in run ");
    var branch = thrown.getMessage().replaceFirst(".* in run ", "");
    assertThat(command.run("show", branch))
        .contains("STOPPED, a branch cannot go on; branch again from its original\n");
    assertThat(rows.runs()).isEqualTo(2);
  }

  @Test
  void shouldBranchAsAProgram() throws Exception {
    // given
    anthropic.stubConversation(notFound("toolu_3", "the fee"));

    // when
    var program = command.asProgram("branch", "first", "2");

    // then
    assertThat(program.complaintsOfOurs()).isEmpty();
    assertThat(program.exitCode()).isZero();
    assertThat(program.printed()).startsWith(COSTS + "# Saved run ").endsWith("the fee\n");
  }

  @Test
  void shouldRefuseToBranchWithoutAKey() throws Exception {
    // when
    var program = command.withoutKey().asProgram("branch", "first", "2");

    // then
    assertThat(program)
        .isEqualTo(
            new PrintedCommand.Program(
                1, "", "Branching calls the paid model; set ANTHROPIC_API_KEY to allow it\n"));
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(rows.runs()).isOne();
  }
}
