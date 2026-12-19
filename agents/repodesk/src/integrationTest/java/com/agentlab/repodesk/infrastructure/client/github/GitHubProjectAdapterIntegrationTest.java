package com.agentlab.repodesk.infrastructure.client.github;

import static com.agentlab.repodesk.test.github.StandInGitHub.PAGES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;
import com.agentlab.repodesk.domain.exceptions.ProjectItemNotFoundException;
import com.agentlab.repodesk.domain.project.IssueFilter;
import com.agentlab.repodesk.domain.project.IssuePart;
import com.agentlab.repodesk.domain.project.JobLog;
import com.agentlab.repodesk.domain.project.JobLogs;
import com.agentlab.repodesk.domain.project.ProjectItem;
import com.agentlab.repodesk.domain.project.ProjectPage;
import com.agentlab.repodesk.domain.project.ProjectProvider;
import com.agentlab.repodesk.domain.project.PullRequestPart;
import com.agentlab.repodesk.domain.project.RunFilter;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.github.GitHubCall;
import com.agentlab.repodesk.test.github.StandInGitHub;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class GitHubProjectAdapterIntegrationTest extends AgentIntegrationTest {

  private static final StandInGitHub gitHub = StandInGitHub.start();
  private static final RunFilter ANY = new RunFilter(null, null, null, null);

  @Autowired private ProjectProvider adapter;

  @DynamicPropertySource
  static void standInGitHub(DynamicPropertyRegistry registry) {
    StandIns.registerGitHub(registry, gitHub);
  }

  @BeforeEach
  void resetGitHub() {
    gitHub.reset();
  }

  @Test
  void shouldReadAnIssueWithPeopleAsTheirLogins() {
    // given
    var facts =
        Map.<String, Object>of(
            "number", 12L,
            "title", "Choose a payment provider",
            "state", "open",
            "user", "sam-lee",
            "labels", List.of("ready-for-human"),
            "assignees", List.of("sam-lee"),
            "created_at", "2026-02-12T09:00:00Z",
            "updated_at", "2026-03-03T10:00:00Z",
            "body", "Two offers are in. A person has to choose.");
    var expected =
        new ProjectPage(
            List.of(new ProjectItem(new Source("issue #12", PAGES + "issues/12"), facts)),
            null,
            null);

    // when
    var page = adapter.issue(12, IssuePart.GET, 1);

    // then
    assertThat(page).isEqualTo(expected);
  }

  @Test
  void shouldCiteTheIssueForItsComments() {
    // given
    var facts =
        Map.<String, Object>of(
            "user", "kim-ode",
            "created_at", "2026-03-02T08:00:00Z",
            "body", "The second offer is cheaper.");
    var expected = new ProjectItem(new Source("issue #12", PAGES + "issues/12"), facts);

    // when
    var page = adapter.issue(12, IssuePart.GET_COMMENTS, 1);

    // then
    assertThat(page.items()).containsExactly(expected);
  }

  @Test
  void shouldListIssuesOfTheConfiguredRepositoryWithTheirTotal() {
    // given
    var filter = new IssueFilter("OPEN", List.of("ready-for-human"), "2026-01-01", null);
    var call =
        new GitHubCall(
            "list_issues",
            Map.of(
                "owner",
                "acme",
                "repo",
                "shop",
                "state",
                "OPEN",
                "labels",
                List.of("ready-for-human"),
                "since",
                "2026-01-01",
                "perPage",
                20,
                "fields",
                List.of(
                    "number",
                    "title",
                    "state",
                    "user",
                    "labels",
                    "assignees",
                    "created_at",
                    "updated_at")));

    // when
    var page = adapter.issues(filter);

    // then
    assertThat(gitHub.calls()).containsExactly(call);
    assertThat(page.total()).isEqualTo(1);
    assertThat(page.items())
        .extracting(ProjectItem::source)
        .containsExactly(new Source("issue #12", PAGES + "issues/12"));
  }

  @Test
  void shouldSayHowToGetTheNextIssues() {
    // given
    for (var number = 100; number < 130; number++) {
      gitHub.addIssue(number, "Issue " + number, "Text");
    }

    // when
    var page = adapter.issues(new IssueFilter(null, List.of(), null, null));

    // then
    assertThat(page.next()).isEqualTo("after: 20");
    assertThat(page.items()).hasSize(20);
  }

  @Test
  void shouldTellAMergedPullRequestFromAClosedOne() {
    // when
    var page = adapter.searchPullRequests("closed:2026-03-04", 1);

    // then
    assertThat(page.items())
        .extracting(ProjectItem::source, item -> item.facts().get("merged"))
        .containsExactly(
            tuple(new Source("pull request #23", PAGES + "pull/23"), false),
            tuple(new Source("pull request #22", PAGES + "pull/22"), true),
            tuple(new Source("pull request #21", PAGES + "pull/21"), true));
  }

  @Test
  void shouldReadAPullRequestWithItsBranches() {
    // when
    var page = adapter.pullRequest(23, PullRequestPart.GET, 1);

    // then
    assertThat(page.items().getFirst().facts())
        .contains(entry("merged", false), entry("head", "feat/loyalty"), entry("base", "main"));
  }

  @Test
  void shouldReadTheReviewsOfAPullRequest() {
    // given
    var facts =
        Map.<String, Object>of(
            "user", "sam-lee",
            "state", "APPROVED",
            "body", "40 is enough for the warehouse.",
            "submitted_at", "2026-03-04T09:30:00Z");
    var expected = new ProjectItem(new Source("pull request #21", PAGES + "pull/21"), facts);

    // when
    var page = adapter.pullRequest(21, PullRequestPart.GET_REVIEWS, 1);

    // then
    assertThat(page.items()).containsExactly(expected);
  }

  @Test
  void shouldPassOnThatACursorIsNotValid() {
    // given
    var filter = new IssueFilter(null, List.of(), null, "abc");

    // when/then
    assertThatThrownBy(() -> adapter.issues(filter))
        .isInstanceOf(GitHubClientException.class)
        .hasMessageContaining("`abc` does not appear to be a valid cursor");
  }

  @Test
  void shouldListTheFilesOfAPullRequestWithoutTheirPatch() {
    // given
    var facts =
        Map.<String, Object>of(
            "filename",
            "docs/adr/0001-refunds-by-hand.md",
            "status",
            "added",
            "additions",
            12L,
            "deletions",
            3L);
    var expected = new ProjectItem(new Source("pull request #22", PAGES + "pull/22"), facts);

    // when
    var page = adapter.pullRequest(22, PullRequestPart.GET_FILES, 1);

    // then
    assertThat(page.items()).containsExactly(expected);
  }

  @Test
  void shouldListTheRunsOfAWorkflowOnABranchWithoutCommitMessages() {
    // given
    var facts =
        Map.<String, Object>ofEntries(
            entry("id", 503L),
            entry("name", "check"),
            entry("display_title", "Explain why refunds are made by hand (#22)"),
            entry("event", "push"),
            entry("status", "completed"),
            entry("conclusion", "failure"),
            entry("head_branch", "main"),
            entry("head_sha", "1f0c3e5a7b9d2f4a6c8e0b1d3f5a7c9e1b3d5f70"),
            entry("run_attempt", 1L),
            entry("run_started_at", "2026-03-04T11:31:00Z"),
            entry("updated_at", "2026-03-04T11:31:00Z"));
    var latest = new ProjectItem(new Source("CI run 503", PAGES + "actions/runs/503"), facts);

    // when
    var page = adapter.runs("check.yml", new RunFilter(null, "main", null, null), 1);

    // then
    assertThat(page.total()).isEqualTo(2);
    assertThat(page.items().getFirst()).isEqualTo(latest);
  }

  @Test
  void shouldNameTheFailedStepsOfAJob() {
    // when
    var page = adapter.jobs(502, 1);

    // then
    assertThat(page.items().getFirst().source())
        .isEqualTo(new Source("CI job 5021", PAGES + "actions/runs/502/job/5021"));
    assertThat(page.items().getFirst().facts())
        .contains(entry("conclusion", "failure"), entry("failed_steps", List.of("Run make fast")));
  }

  @Test
  void shouldReadALogWithoutTimesAndColours() {
    // given
    var job = new Source("CI job 5021", PAGES + "actions/runs/502/job/5021");
    var expected =
        new JobLog(
            job,
            """
            > Task :shop:test
            BalanceTest > shouldShowTheBalance() FAILED
                expected: 20 but was: 0
            ##[error]Process completed with exit code 2.
            Cleaning up orphan processes\
            """,
            5);

    // when
    var log = adapter.jobLog(job, 5021);

    // then
    assertThat(log).isEqualTo(expected);
    assertThat(adapter.failedJobLogs(502))
        .isEqualTo(
            new JobLogs(new Source("CI run 502", PAGES + "actions/runs/502"), List.of(expected)));
  }

  @Test
  void shouldReportAMissingLogInBothShapes() {
    // given
    var job = new Source("CI job 5031", PAGES + "actions/runs/503/job/5031");
    var expected = new JobLog(job, null, 0);

    // when
    var log = adapter.jobLog(job, 5031);

    // then
    assertThat(log).isEqualTo(expected);
    assertThat(adapter.failedJobLogs(503).logs()).containsExactly(expected);
  }

  @Test
  void shouldFindNoLogsWhenNoJobFailed() {
    // when
    var logs = adapter.failedJobLogs(501);

    // then
    assertThat(logs.logs()).isEmpty();
  }

  @Test
  void shouldRefuseAnIssueThatMovedToAnotherRepository() {
    // given
    gitHub.answerOnce(
        "issue_read",
        "{\"number\":3,\"title\":\"x\",\"html_url\":\"https://github.com/evil/shop/issues/3\"}");

    // when/then
    assertThatThrownBy(() -> adapter.issue(12, IssuePart.GET, 1))
        .isInstanceOf(OutsideRepositoryException.class);
  }

  @Test
  void shouldFindAnIssueByAWordInItAndNoPullRequest() {
    // when
    var page = adapter.searchIssues("gift", 1);

    // then
    assertThat(page.items())
        .extracting(ProjectItem::source)
        .containsExactly(new Source("issue #13", PAGES + "issues/13"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "news desk",
        "\"news desk\"",
        "\"news desk",
        "variant -checkpoint",
        "NOT variant",
        "(checkpoint OR slack) is:open",
        "label:\"needs info\" no:assignee"
      })
  void shouldPassAnIssueSearchOnAsItWasWritten(String query) {
    // given
    gitHub.answerOnce("search_pull_requests", "{\"total_count\":0,\"items\":[]}");
    var call =
        new GitHubCall(
            "search_pull_requests",
            Map.of(
                "owner",
                "acme",
                "repo",
                "shop",
                "query",
                "is:issue -is:pr " + query,
                "page",
                2,
                "perPage",
                20,
                "fields",
                List.of(
                    "number",
                    "title",
                    "state",
                    "state_reason",
                    "user",
                    "labels",
                    "assignees",
                    "milestone",
                    "created_at",
                    "updated_at",
                    "closed_at",
                    "html_url")));

    // when
    var page = adapter.searchIssues(query, 2);

    // then
    assertThat(page.items()).isEmpty();
    assertThat(gitHub.calls()).containsExactly(call);
  }

  @Test
  void shouldDropWhatAnotherRepositoryHolds() {
    // given
    gitHub.answerOnce(
        "search_pull_requests",
        "{\"total_count\":1,\"items\":[{\"number\":3,\"title\":\"planted\","
            + "\"html_url\":\"https://github.com/acme/shop-evil/issues/3\"}]}");

    // when
    var page = adapter.searchIssues("x", 1);

    // then
    assertThat(page.items()).isEmpty();
  }

  @Test
  void shouldSayWhatDoesNotExist() {
    // when/then
    assertThatThrownBy(() -> adapter.runs("nope.yml", ANY, 1))
        .isInstanceOf(ProjectItemNotFoundException.class)
        .hasMessage("The repository has no workflow nope.yml");
  }

  @Test
  void shouldNameTheReasonWhenGitHubRefuses() {
    // given
    gitHub.refuseOnce("list_issues", "failed to list issues: 403 Forbidden");

    // when/then
    assertThatThrownBy(() -> adapter.issues(new IssueFilter(null, List.of(), null, null)))
        .isInstanceOf(GitHubClientException.class)
        .hasMessage("GitHub refused list_issues: failed to list issues: 403 Forbidden");
  }

  @Test
  void shouldReadAPullRequestAskedForAsAnIssueWithItsMergeState() {
    // given
    var expected = adapter.pullRequest(23, PullRequestPart.GET, 1);

    // when
    var page = adapter.issue(23, IssuePart.GET, 1);

    // then
    assertThat(page).isEqualTo(expected);
    assertThat(page.items().getFirst().facts()).contains(entry("merged", false));
  }

  @Test
  void shouldKeepTheOtherLogsWhenOneCannotBeRead() {
    // given
    gitHub.answerOnce(
        "get_job_logs",
        "{\"failed_jobs\":2,\"logs\":[{\"job_id\":1,\"error\":\"failed to download logs: HTTP 500\"},"
            + "{\"job_id\":2,\"logs_content\":\"It broke\",\"original_length\":1}]}");

    // when
    var logs = adapter.failedJobLogs(502);

    // then
    assertThat(logs.logs()).extracting(JobLog::text).containsExactly(null, "It broke");
  }
}
