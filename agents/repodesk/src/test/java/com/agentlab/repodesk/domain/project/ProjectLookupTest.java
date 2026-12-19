package com.agentlab.repodesk.domain.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;
import com.agentlab.repodesk.domain.repository.RepositoryName;
import com.agentlab.repodesk.domain.repository.RepositoryScope;
import com.agentlab.repodesk.domain.repository.SearchRequest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProjectLookupTest {

  private static final Source JOB =
      new Source("CI job 5", "https://github.com/acme/shop/actions/runs/4/job/5");
  private static final ProjectPage PAGE =
      new ProjectPage(List.of(new ProjectItem(JOB, Map.of("state", "open"))), 1, null);

  private final ProjectProvider provider = mock(ProjectProvider.class);
  private final ProjectLookup lookup =
      new ProjectLookup(new RepositoryScope(RepositoryName.of("acme/shop")), provider);

  static Stream<Consumer<ProjectLookup>> callsOutsideTheRepository() {
    return Stream.of(
        lookup -> lookup.issue(new IssueReadRequest("evil", null, "get", 1, null)),
        lookup -> lookup.issues(new IssueListRequest("evil", null, null, null, null, null)),
        lookup -> lookup.searchIssues(new SearchRequest(null, "other", "x", null)),
        lookup -> lookup.searchIssues(new SearchRequest(null, null, "x repo:evil/shop", null)),
        lookup -> lookup.pullRequest(new PullRequestReadRequest(null, "other", "get", 1, null)),
        lookup -> lookup.searchPullRequests(new SearchRequest("evil", null, "x", null)),
        lookup -> lookup.searchPullRequests(new SearchRequest(null, null, "x org:evil", null)),
        lookup -> lookup.searchIssues(new SearchRequest(null, null, "x .repo:evil/shop", null)),
        lookup -> lookup.searchPullRequests(new SearchRequest(null, null, "x user:evil", null)),
        lookup -> lookup.runs(new RunsRequest("evil", null, "list_workflow_runs", null, 1, null)),
        lookup -> lookup.jobLogs(new JobLogsRequest(null, "other", 5L, null), List.of(JOB)));
  }

  static Stream<Arguments> invalidCalls() {
    return Stream.of(
        arguments(
            (Consumer<ProjectLookup>)
                lookup -> lookup.issue(new IssueReadRequest(null, null, "get_sub_issues", 1, null)),
            "The method is one of get, get_comments"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup -> lookup.issue(new IssueReadRequest(null, null, "get", null, null)),
            "The issue_number is missing or not positive"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup ->
                    lookup.pullRequest(new PullRequestReadRequest(null, null, "get_diff", 1, null)),
            "The method is one of get, get_files, get_reviews, get_comments"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup ->
                    lookup.pullRequest(new PullRequestReadRequest(null, null, "get", 0, null)),
            "The pullNumber is missing or not positive"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup -> lookup.runs(new RunsRequest(null, null, null, null, null, null)),
            "The method is one of list_workflow_runs, list_workflow_jobs"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup ->
                    lookup.runs(
                        new RunsRequest(null, null, "list_workflow_jobs", "x.yml", null, null)),
            "The resource_id is the ID of a run"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup -> lookup.jobLogs(new JobLogsRequest(null, null, null, null), List.of()),
            "The run_id is missing or not positive"),
        arguments(
            (Consumer<ProjectLookup>)
                lookup -> lookup.jobLogs(new JobLogsRequest(null, null, 6L, null), List.of(JOB)),
            "Job 6 was not listed; list the jobs of its run first"));
  }

  @ParameterizedTest
  @MethodSource("callsOutsideTheRepository")
  void shouldRefuseACallOutsideTheRepository(Consumer<ProjectLookup> call) {
    // when/then
    assertThatThrownBy(() -> call.accept(lookup)).isInstanceOf(OutsideRepositoryException.class);
    then(provider).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @MethodSource("invalidCalls")
  void shouldNameWhatIsWrongWithACall(Consumer<ProjectLookup> call, String problem) {
    // when/then
    assertThatThrownBy(() -> call.accept(lookup))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage(problem);
    then(provider).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @ValueSource(strings = {"../../evil/shop/x.yml", "a/b.yml", "..", "x y", "a..b", ".yml", "a?b"})
  void shouldRefuseAWorkflowThatIsNotAName(String workflow) {
    // given
    var request = new RunsRequest(null, null, "list_workflow_runs", workflow, null, null);

    // when/then
    assertThatThrownBy(() -> lookup.runs(request))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("The workflow is a file name such as check.yml, or its ID");
  }

  @ParameterizedTest
  @ValueSource(strings = {"assignee:sam is:open", "author:sam", "merged:2026-03-04", "-label:a"})
  void shouldLetQualifiersOfTheProjectThrough(String query) {
    // given
    given(provider.searchPullRequests(query, 1)).willReturn(PAGE);

    // when
    var found = lookup.searchPullRequests(new SearchRequest(null, null, query, null));

    // then
    assertThat(found).isEqualTo(PAGE);
  }

  @Test
  void shouldListTheRunsOfAllWorkflowsWithoutAFilter() {
    // given
    given(provider.runs(null, new RunFilter(null, null, null, null), 1)).willReturn(PAGE);

    // when
    var found = lookup.runs(new RunsRequest(null, null, "list_workflow_runs", " ", null, null));

    // then
    assertThat(found).isEqualTo(PAGE);
  }

  @Test
  void shouldNotTakeAFolderForAJob() {
    // given
    var folder = new Source("ci/job/5", "https://github.com/acme/shop/tree/main/ci/job/5");
    var request = new JobLogsRequest(null, null, 5L, null);

    // when/then
    assertThatThrownBy(() -> lookup.jobLogs(request, List.of(folder)))
        .isInstanceOf(InvalidToolArgumentException.class);
  }

  @Test
  void shouldReadTheLogOfAJobThatWasListed() {
    // given
    var log = new JobLog(JOB, "done", 1);
    given(provider.jobLog(JOB, 5)).willReturn(log);

    // when
    var logs = lookup.jobLogs(new JobLogsRequest(null, null, 5L, null), List.of(JOB));

    // then
    assertThat(logs).isEqualTo(new JobLogs(null, List.of(log)));
  }

  @Test
  void shouldReadTheLogsOfTheFailedJobsOfARun() {
    // given
    var log = new JobLog(JOB, null, 0);
    given(provider.failedJobLogs(4)).willReturn(new JobLogs(null, List.of(log)));

    // when
    var logs = lookup.jobLogs(new JobLogsRequest(null, null, null, 4L), List.of());

    // then
    assertThat(logs).isEqualTo(new JobLogs(null, List.of(log)));
  }
}
