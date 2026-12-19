package com.agentlab.newsdesk.domain.digest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.newsdesk.domain.exceptions.UnknownVariantException;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VariantTest {

  @Test
  void shouldFindAVariantByItsId() {
    // when
    var variant = Variant.of("baseline");

    // then
    assertThat(variant).isEqualTo(Variant.BASELINE);
  }

  @ParameterizedTest
  @ValueSource(strings = {"chain", "BASELINE", ""})
  void shouldRefuseAnUnknownVariant(String id) {
    // when/then
    assertThatThrownBy(() -> Variant.of(id))
        .isInstanceOf(UnknownVariantException.class)
        .hasMessage("Unknown variant; the variants are: baseline");
  }

  @Test
  void shouldBuildTheBaselineWhenNoVariantIsNamed() {
    // given
    var date = LocalDate.parse("2026-02-10");

    // when
    var query = new DigestQuery(date, null);

    // then
    assertThat(query).isEqualTo(new DigestQuery(date, Variant.BASELINE));
  }
}
