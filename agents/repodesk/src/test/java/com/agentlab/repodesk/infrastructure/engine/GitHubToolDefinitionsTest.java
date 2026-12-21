package com.agentlab.repodesk.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tools.jackson.dataformat.yaml.YAMLMapper;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.definition.ToolDefinition;

class GitHubToolDefinitionsTest {

  @Test
  void shouldKeepGitHubsWordsAndLeaveOutWhatCodeSets() {
    // given
    var expected =
        ToolDefinition.builder()
            .name("github_get_file_contents")
            .description("Get the contents of a file or directory from a GitHub repository")
            .inputSchema(
                "{\"type\":\"object\",\"properties\":{\"path\":{\"type\":\"string\","
                    + "\"description\":\"Path to file/directory\",\"default\":\"/\"}}}")
            .build();

    // when
    var definition = GitHubToolDefinitions.of("get_file_contents");

    // then
    assertThat(definition).isEqualTo(expected);
  }

  @Test
  void shouldKeepTheQueryRequired() {
    // when
    var definition = GitHubToolDefinitions.of("search_code");

    // then
    assertThat(definition.inputSchema()).endsWith("\"required\":[\"query\"]}");
  }

  @Test
  void shouldFailForAToolTheServerDoesNotHave() {
    // when/then
    assertThatThrownBy(() -> GitHubToolDefinitions.of("create_issue"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("No GitHub tool create_issue");
  }

  @Test
  void shouldComeFromTheVersionDockerComposeRuns() {
    // when
    var compose = new YAMLMapper().readTree(Path.of("../../compose.yaml").toFile());

    // then
    assertThat(compose.at("/services/github-mcp/image").asString())
        .startsWith(
            "ghcr.io/github/github-mcp-server:" + GitHubToolDefinitions.SERVER_VERSION + "@");
  }

  @Test
  void shouldOfferOnlyTheMethodsOnTheAllowlistAndNotMentionTheOthers() {
    // when
    var definition =
        GitHubToolDefinitions.of(
            "actions_list", List.of("list_workflow_runs", "list_workflow_jobs"));

    // then
    assertThat(definition.inputSchema())
        .contains(
            "\"enum\":[\"list_workflow_runs\",\"list_workflow_jobs\"]", "workflow_runs_filter")
        .doesNotContain(
            "list_workflows",
            "workflow_jobs_filter",
            "Do not provide any resource ID",
            "artifacts");
    assertThat(definition.description()).doesNotContain("artifacts", "list workflows");
  }

  @Test
  void shouldLeaveOutAParameterThatOnlyADroppedMethodUses() {
    // when
    var definition = GitHubToolDefinitions.of("pull_request_read", List.of("get", "get_files"));

    // then
    assertThat(definition.inputSchema())
        .contains("get_files - Get the list of files")
        .doesNotContain("get_diff", "get_check_runs", "\"after\"", "perPage");
  }

  @Test
  void shouldNotNameTheSwitchForFailedJobsThatCodeSets() {
    // when
    var definition = GitHubToolDefinitions.of("get_job_logs");

    // then
    assertThat(definition.toString()).doesNotContain("failed_only", "tail_lines");
  }

  @Test
  void shouldAskForWordsInAnIssueSearch() {
    // when
    var definition = GitHubToolDefinitions.of("search_issues");

    // then
    assertThat(definition.description())
        .isEqualTo(
            "Search for issues using GitHub issues search syntax, already scoped to is:issue. An"
                + " issue is found when it holds every word, so use one or two words.");
    assertThat(definition.inputSchema())
        .contains("Search query using GitHub issues search syntax")
        .doesNotContain("natural language");
  }
}
