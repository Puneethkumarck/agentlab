package com.agentlab.repodesk.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tools.jackson.dataformat.yaml.YAMLMapper;

import java.nio.file.Path;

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
}
