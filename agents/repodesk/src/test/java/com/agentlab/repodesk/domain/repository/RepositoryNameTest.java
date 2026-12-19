package com.agentlab.repodesk.domain.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RepositoryNameTest {

  @Test
  void shouldReadOwnerAndName() {
    // given
    var expected = new RepositoryName("acme", "shop.api");

    // when
    var repository = RepositoryName.of("acme/shop.api");

    // then
    assertThat(repository).isEqualTo(expected).hasToString("acme/shop.api");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "acme", "acme/", "/shop", "acme/shop/api", "acme/sh op", "acme/.."})
  void shouldRefuseAnythingElse(String text) {
    // when/then
    assertThatThrownBy(() -> RepositoryName.of(text))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A repository is named owner/name: " + text);
  }

  @ParameterizedTest
  @CsvSource({"acme/shop, true", "ACME/Shop, true", "acme/shop-api, false", "evil/shop, false"})
  void shouldMatchItsFullNameInAnyCase(String fullName, boolean expected) {
    // given
    var repository = new RepositoryName("acme", "shop");

    // when
    var matches = repository.matches(fullName);

    // then
    assertThat(matches).isEqualTo(expected);
  }
}
