package com.agentlab.repodesk.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RepodeskPropertiesTest {

  @ParameterizedTest
  @CsvSource({"0, 10", "100, 0"})
  void shouldRefuseSizesBelowOne(int resultMaxChars, int searchPageSize) {
    // when/then
    assertThatThrownBy(() -> new RepodeskProperties.Tools(resultMaxChars, searchPageSize))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The sizes of repodesk.tools must be positive");
  }

  @Test
  void shouldNotPrintTheGitHubToken() {
    // given
    var second = Duration.ofSeconds(1);
    var properties = new GitHubProperties("url", "github_pat_secret", second, second);

    // when
    var printed = properties.toString();

    // then
    assertThat(printed).isEqualTo("GitHubProperties[url=url, hasToken=true]");
  }
}
