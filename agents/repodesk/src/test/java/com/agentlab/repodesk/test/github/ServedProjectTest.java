package com.agentlab.repodesk.test.github;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ServedProjectTest {

  private final ServedProject project = new ServedProject(MadeUpShop.load());

  @ParameterizedTest
  @CsvSource({
    "search_issues, provider, ''",
    "search_issues, is:open provider, ''",
    "search_issues, label:ready-for-human, {\"number\":12}",
    "search_pull_requests, provider, ''",
    "search_pull_requests, is:issue -is:pr provider, {\"number\":12}"
  })
  void shouldSearchIssuesAsThePinnedServerDoes(String tool, String query, String found) {
    // given
    var arguments = Map.<String, Object>of("query", query, "fields", List.of("number"));

    // when
    var answer = project.call(tool, arguments);

    // then
    assertThat(answer.toString()).contains("\"items\":[" + found + "]");
  }
}
