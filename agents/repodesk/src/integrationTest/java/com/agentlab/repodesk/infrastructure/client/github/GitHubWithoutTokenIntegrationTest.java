package com.agentlab.repodesk.infrastructure.client.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.repository.RepositoryProvider;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.github.StandInGitHub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class GitHubWithoutTokenIntegrationTest extends AgentIntegrationTest {

  private static final StandInGitHub gitHub = StandInGitHub.start();

  @Autowired private RepositoryProvider adapter;

  @DynamicPropertySource
  static void standInGitHub(DynamicPropertyRegistry registry) {
    StandIns.registerGitHub(registry, gitHub);
    registry.add("application.clients.github.token", () -> "");
  }

  @Test
  void shouldReportTheMissingTokenWithoutTryingAgain() {
    // when/then
    assertThatThrownBy(() -> adapter.read("README.md"))
        .isInstanceOf(GitHubClientException.class)
        .hasMessage("GitHub refused get_file_contents: no valid token");
    assertThat(gitHub.unauthorized()).isEqualTo(1);
  }
}
