package com.agentlab.repodesk.domain.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GitHubClientExceptionTest {

  @ParameterizedTest
  @CsvSource({
    "GET https://api.github.com/repos/acme/shop: 401 Bad credentials [], true",
    "GET https://api.github.com/search/code: 403 Resource not accessible [], true",
    "GET https://api.github.com/search/code: 429 [], true",
    "GET https://api.github.com/search/code: 403 API rate limit exceeded, true",
    "no valid token, true",
    "GET https://api.github.com/repos/acme/shop/issues/403: 404 Not Found [], false",
    "GET https://api.github.com/search/code: 422 Validation Failed, false"
  })
  void shouldTellARefusedAccessFromARefusedQuery(String reason, boolean expected) {
    // when
    var refused = GitHubClientException.refused("search_code", reason);

    // then
    assertThat(refused.isAccessDenied()).isEqualTo(expected);
  }
}
