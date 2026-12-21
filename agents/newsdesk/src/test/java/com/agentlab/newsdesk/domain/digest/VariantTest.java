package com.agentlab.newsdesk.domain.digest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.newsdesk.domain.exceptions.UnknownVariantException;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class VariantTest {

  @ParameterizedTest
  @EnumSource(Variant.class)
  void shouldFindAVariantByItsId(Variant expected) {
    // when
    var variant = Variant.of(expected.id());

    // then
    assertThat(variant).isEqualTo(expected);
  }

  @ParameterizedTest
  @ValueSource(strings = {"unknown", "BASELINE", ""})
  void shouldRefuseAnUnknownVariant(String id) {
    // when/then
    assertThatThrownBy(() -> Variant.of(id))
        .isInstanceOf(UnknownVariantException.class)
        .hasMessage(
            "Unknown variant; the variants are: baseline, chain, route, parallel, orchestrator-workers, evaluator-optimizer");
  }

  @Test
  void shouldBuildTheChainWhenNoVariantIsNamed() {
    // given
    var date = LocalDate.parse("2026-02-10");

    // when
    var query = new DigestQuery(date, null, false);

    // then
    assertThat(query).isEqualTo(new DigestQuery(date, Variant.CHAIN, false));
  }
}
