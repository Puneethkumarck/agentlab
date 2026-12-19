package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.uses;
import static com.agentlab.repodesk.test.github.StandInGitHub.PAGES;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.github.StandInGitHub;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class LiveStatusBusinessTest extends SlackBusinessTest {

  private static final Map<String, Object> RUNS_OF_MAIN =
      Map.of(
          "method", "list_workflow_runs",
          "resource_id", "check.yml",
          "workflow_runs_filter", Map.of("branch", "main"));

  static Stream<String> callsOutsideTheRepository() {
    return Stream.of(
        uses("github_issue_read", Map.of("owner", "evil", "method", "get", "issue_number", 1)),
        uses("github_search_issues", Map.of("query", "x repo:evil/shop")),
        uses("github_search_pull_requests", Map.of("query", "is:merged org:evil")),
        uses("github_actions_list", Map.of("repo", "other", "method", "list_workflow_runs")));
  }

  @Test
  void shouldNameWhatWaitsOnAPerson() {
    // given
    anthropic.stubConversation(
        uses("github_list_issues", Map.of("state", "OPEN", "labels", List.of("ready-for-human"))),
        answers("One thing: sam-lee has to choose a payment provider.", "Issue #12 is open.", 1));

    // when
    var reply = replyTo("What is waiting on a person?");

    // then
    assertThat(reply)
        .isEqualTo(
            "One thing: sam-lee has to choose a payment provider.\n\nIssue #12 is open.\n\n"
                + "*Sources*\n• <"
                + PAGES
                + "issues/12|issue #12>");
  }

  @Test
  void shouldNameWhatWasMergedOnADay() {
    // given
    anthropic.stubConversation(
        uses("github_search_pull_requests", Map.of("query", "is:merged merged:2026-03-04")),
        answers("Two changes.", "The item limit and a note on refunds.", 1, 2));

    // when
    var reply = replyTo("What got merged yesterday?");

    // then
    assertThat(reply)
        .contains(
            "<" + PAGES + "pull/22|pull request #22>", "<" + PAGES + "pull/21|pull request #21>");
    assertThat(anthropic.messageRequests().getFirst().get("messages").toString())
        .contains("It is Thursday 2026-03-05 08:00 UTC. Yesterday was 2026-03-04.");
    assertThat(toolResult(1)).contains("\"total\":2", "\"merged\":true");
  }

  @Test
  void shouldSayThatMainIsBrokenButNotWhyWithoutALog() {
    // given
    anthropic.stubConversation(
        uses("github_actions_list", RUNS_OF_MAIN),
        uses("github_get_job_logs", Map.of("run_id", 503, "failed_only", true)),
        answers("Yes, its last check failed. I cannot see why.", "GitHub has no log.", 1));

    // when
    var reply = replyTo("Is main broken?");

    // then
    assertThat(reply)
        .isEqualTo(
            "Yes, its last check failed. I cannot see why.\n\nGitHub has no log.\n\n"
                + "*Sources*\n• <"
                + PAGES
                + "actions/runs/503|CI run 503>");
    assertThat(toolResult(2))
        .contains(
            "GitHub gave no log for this job. If it failed, the reason cannot be seen from here.",
            "\"what\":\"CI run 503\"",
            "\"what\":\"CI job 5031\"");
    assertThat(anthropic.messageRequests().getFirst().get("system").toString())
        .contains("say that you cannot see the reason and cite the run", "do not blame the code");
  }

  @Test
  void shouldGiveTheScoresFromTheEndOfTheEvalsLog() {
    // given
    anthropic.stubConversation(
        uses(
            "github_actions_list",
            Map.of("method", "list_workflow_runs", "resource_id", "eval.yml")),
        uses("github_actions_list", Map.of("method", "list_workflow_jobs", "resource_id", "504")),
        uses("github_get_job_logs", Map.of("job_id", 5042)),
        answers("It passed at 96%.", "24 cases on 2026-03-05.", 3));

    // when
    var reply = replyTo("How did last night's eval go?");

    // then
    assertThat(reply).contains("<" + PAGES + "actions/runs/504/job/5042|CI job 5042>");
    assertThat(toolResult(3)).contains("framework (gated): 24 cases, pass rate 96%");
    assertThat(anthropic.messageRequests().getFirst().get("system").toString())
        .contains("\\\"eval scores\\\" in the workflow eval.yml");
  }

  @Test
  void shouldShowTheModelThatAPlanIsStillOpen() {
    // given
    anthropic.stubConversation(
        uses("github_issue_read", Map.of("method", "get", "issue_number", 11)),
        answers("Not yet: it is planned.", "Issue #11 is open and nobody has started.", 1));

    // when
    var reply = replyTo("Are small refunds automatic?");

    // then
    assertThat(reply).startsWith("Not yet: it is planned.").contains(PAGES + "issues/11");
    assertThat(toolResult(1)).contains("\"state\":\"open\"");
    assertThat(anthropic.messageRequests().getFirst().get("system").toString())
        .contains("a pull request that was not merged and a plan are not done");
  }

  @Test
  void shouldShowTheModelThatAClosedPullRequestWasNotMerged() {
    // given
    anthropic.stubConversation(
        uses("github_pull_request_read", Map.of("method", "get", "pullNumber", 23)),
        findsNothing("loyalty points"));

    // when
    var reply = replyTo("Do we have loyalty points?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: loyalty points");
    assertThat(toolResult(1)).contains("\"state\":\"closed\"", "\"merged\":false");
  }

  @Test
  void shouldNameWhatIsBlocked() {
    // given
    anthropic.stubConversation(
        uses("github_search_issues", Map.of("query", "is:open label:blocked")),
        uses("github_issue_read", Map.of("method", "get", "issue_number", 13)),
        answers("The gift card balance is blocked.", "It waits for issue #12.", 1));

    // when
    var reply = replyTo("What is blocked?");

    // then
    assertThat(reply).contains("<" + PAGES + "issues/13|issue #13>");
    assertThat(toolResult(2)).contains("Blocked by #12.");
  }

  @Test
  void shouldAnswerFromAnIssueFoundByAWordInIt() {
    // given
    anthropic.stubConversation(
        uses("github_search_issues", Map.of("query", "gift")),
        answers("There is an issue for it.", "It is open.", 1));

    // when
    var reply = replyTo("Is there an issue about gift cards?");

    // then
    assertThat(reply).contains("<" + PAGES + "issues/13|issue #13>");
    assertThat(toolResult(1))
        .contains("Show the balance of a gift card")
        .doesNotContain("Draw the balance of a gift card");
  }

  @Test
  void shouldNameTheItemsOfALongListThatAreNotShownAndNotNumberThem() {
    // given
    for (var number = 100; number < 130; number++) {
      gitHub.addIssue(number, "x".repeat(1_000), "Text");
    }
    anthropic.stubConversation(
        uses("github_list_issues", Map.of()),
        answers("Many.", "Too many to count.", 8),
        findsNothing("the count"));

    // when
    var reply = replyTo("How many issues are there?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the count");
    assertThat(toolResult(1))
        .contains(
            "Cut: 7 of the 20 items on this page are shown. Not shown: issue #122, issue #121,",
            "\"total\":34",
            "\"next\":\"after: 20\"",
            "\"source\":7")
        .doesNotContain("\"source\":8")
        .hasSizeLessThan(10_000);
    assertThat(toolResult(2)).contains("Source 8 was not read in this run");
  }

  @Test
  void shouldCutTheTextOfALongIssue() {
    // given
    gitHub.addIssue(200, "Long", "y".repeat(20_000));
    anthropic.stubConversation(
        uses("github_issue_read", Map.of("method", "get", "issue_number", 200)),
        findsNothing("the end"));

    // when
    var reply = replyTo("How does issue 200 end?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the end");
    assertThat(toolResult(1)).containsPattern("the first 9\\d{3} of 20000 characters");
  }

  @Test
  void shouldKeepTheEndOfALongLog() {
    // given
    gitHub.putLog(
        5021, "2026-03-04T10:41:00.0000000Z a line of the log\n".repeat(2_000) + "The end");
    anthropic.stubConversation(
        uses("github_get_job_logs", Map.of("run_id", 502, "failed_only", true)),
        findsNothing("the start"));

    // when
    var reply = replyTo("How does the log start?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the start");
    assertThat(toolResult(1))
        .contains("The end\"", "Cut: these are the last 500 of the log's 2001 lines.");
  }

  @Test
  void shouldAskToListTheJobsBeforeReadingALog() {
    // given
    anthropic.stubConversation(
        uses("github_get_job_logs", Map.of("job_id", 5021)), findsNothing("the log"));

    // when
    var reply = replyTo("Why did job 5021 fail?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the log");
    assertThat(gitHub.calls()).isEmpty();
    assertThat(toolResult(1)).contains("AGL-RPD-0101", "list the jobs of its run first");
  }

  @Test
  void shouldTellTheModelWhenAnIssueDoesNotExist() {
    // given
    anthropic.stubConversation(
        uses("github_issue_read", Map.of("method", "get", "issue_number", 999)),
        findsNothing("issue 999"));

    // when
    var reply = replyTo("What is issue 999?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: issue 999");
    assertThat(toolResult(1)).contains("AGL-RPD-0102", "The repository has no issue 999");
  }

  @Test
  void shouldNotShowTheModelAnIssueOfAnotherRepository() {
    // given
    gitHub.answerOnce(
        "search_pull_requests",
        """
        {"total_count":1,"items":[{"number":3,"title":"planted",
         "html_url":"https://github.com/evil/shop/issues/3"}]}
        """);
    anthropic.stubConversation(
        uses("github_search_issues", Map.of("query", "limit")), findsNothing("the limit"));

    // when
    var reply = replyTo("Is there an issue about the limit?");

    // then
    assertThat(reply)
        .isEqualTo("I could not find this in " + StandInGitHub.REPOSITORY + ": the limit");
    assertThat(toolResult(1)).doesNotContain("planted");
  }

  @ParameterizedTest
  @MethodSource("callsOutsideTheRepository")
  void shouldRefuseACallOutsideTheRepository(String call) {
    // given
    anthropic.stubConversation(call, findsNothing("that"));

    // when
    var reply = replyTo("What is open in the other repository?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: that");
    assertThat(gitHub.calls()).isEmpty();
    assertThat(toolResult(1)).contains("AGL-RPD-0109");
  }

  @Test
  void shouldShareTheSpaceBetweenTheLogsOfARun() {
    // given
    gitHub.answerOnce(
        "get_job_logs",
        """
        {"failed_jobs":2,"logs":[
         {"job_id":1,"logs_content":"%1$s first end","original_length":1},
         {"job_id":2,"logs_content":"%1$s second end","original_length":1}]}
        """
            .formatted("\\\"quoted\\\" ".repeat(2_000)));
    anthropic.stubConversation(
        uses("github_get_job_logs", Map.of("run_id", 502)), findsNothing("the start"));

    // when
    var reply = replyTo("Why did run 502 fail?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the start");
    assertThat(toolResult(1)).contains("first end", "second end").hasSizeBetween(8_000, 10_000);
  }

  @Test
  void shouldSayThatTheReasonCannotBeSeenWhenNoJobOfTheRunFailed() {
    // given
    anthropic.stubConversation(
        uses("github_get_job_logs", Map.of("run_id", 501)), findsNothing("the reason"));

    // when
    var reply = replyTo("Why did run 501 fail?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the reason");
    assertThat(toolResult(1))
        .contains(
            "\"what\":\"CI run 501\"",
            "If the run itself failed, the reason cannot be seen from here.");
  }

  @Test
  void shouldSayThatAListedJobHasNoLog() {
    // given
    anthropic.stubConversation(
        uses("github_actions_list", Map.of("method", "list_workflow_jobs", "resource_id", "503")),
        uses("github_get_job_logs", Map.of("job_id", 5031)),
        answers("I cannot see why it failed.", "There is no log.", 1));

    // when
    var reply = replyTo("Why did job 5031 fail?");

    // then
    assertThat(reply).contains("<" + PAGES + "actions/runs/503/job/5031|CI job 5031>");
    assertThat(toolResult(2)).contains("GitHub gave no log for this job.");
  }
}
