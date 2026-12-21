package com.agentlab.repodesk.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RepodeskPropertiesTest {

  @ParameterizedTest
  @CsvSource({
    "0, 10, 20, 5, 500",
    "100, 0, 20, 5, 500",
    "100, 10, 0, 5, 500",
    "100, 10, 20, 0, 500",
    "100, 10, 20, 5, 0"
  })
  void shouldRefuseSizesBelowOne(
      int resultMaxChars, int searchPageSize, int listPageSize, int commentPageSize, int logLines) {
    // when/then
    assertThatThrownBy(() ->
            new RepodeskProperties.Tools(
                resultMaxChars, searchPageSize, listPageSize, commentPageSize, logLines))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The sizes of repodesk.tools must be positive");
  }

  @Test
  void shouldRefuseAThreadSizeThatHoldsNoMessages() {
    // when/then
    assertThatThrownBy(() -> new RepodeskProperties.ThreadSize(999))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("repodesk.thread.max-chars must be at least 1000");
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1"})
  void shouldRefuseACapThatStopsEverything(BigDecimal cap) {
    // when/then
    assertThatThrownBy(() -> new RepodeskProperties.Spending(cap))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("repodesk.spending.daily-cap must be positive");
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

  @Test
  void shouldRefuseAnOfferThatEndsAtOnce() {
    // when/then
    assertThatThrownBy(() -> new RepodeskProperties.Offer(Duration.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("repodesk.offer.lifetime must be positive");
  }
}
