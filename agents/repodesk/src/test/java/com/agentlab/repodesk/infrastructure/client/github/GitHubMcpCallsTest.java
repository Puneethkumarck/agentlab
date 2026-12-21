package com.agentlab.repodesk.infrastructure.client.github;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubRateLimitException;
import com.agentlab.repodesk.domain.exceptions.GitHubServerException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GitHubMcpCallsTest {

  @ParameterizedTest
  @CsvSource({
    "GET https://api.github.com/repos/acme/shop: 401 Bad credentials [], true",
    "GET https://api.github.com/search/code: 403 Resource not accessible [], true",
    "GET https://api.github.com/repos/acme/shop/issues/403: 422 Validation Failed, false",
    "GET https://api.github.com/search/code: 422 Validation Failed, false"
  })
  void shouldTellARefusedAccessFromARefusedQuery(String reason, boolean denied) {
    // when
    var failure = GitHubMcpCalls.failed("search_code", reason);

    // then
    assertThat(failure)
        .isInstanceOfSatisfying(
            GitHubClientException.class,
            refused -> assertThat(refused.isAccessDenied()).isEqualTo(denied));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "GET https://api.github.com/search/code: 429 []",
        "GET https://api.github.com/x: 403 API rate limit exceeded []",
        "GitHub API rate limit exceeded. Retry after 35s."
      })
  void shouldTellARateLimitFromARefusal(String reason) {
    // when
    var failure = GitHubMcpCalls.failed("search_code", reason);

    // then
    assertThat(failure)
        .isInstanceOf(GitHubRateLimitException.class)
        .hasMessage("GitHub limits the rate of search_code: " + reason);
  }

  @Test
  void shouldKeepTheWaitAtTheEndOfALongReason() {
    // when
    var failure =
        GitHubMcpCalls.failed("search_code", "x".repeat(600) + " rate limit [rate reset in 35s]");

    // then
    assertThat(failure)
        .hasMessage(
            "GitHub limits the rate of search_code: "
                + "x".repeat(469)
                + " rate limit [rate reset in 35s]");
  }

  @ParameterizedTest
  @ValueSource(strings = {"500 ", "502 Bad Gateway []", "503 Service Unavailable []"})
  void shouldCountAServerErrorBehindTheMcpServerAsUnavailable(String status) {
    // when
    var failure =
        GitHubMcpCalls.failed("search_code", "GET https://api.github.com/search/code: " + status);

    // then
    assertThat(failure)
        .isInstanceOf(GitHubServerException.class)
        .hasMessage("GitHub is unavailable for search_code");
  }
}
