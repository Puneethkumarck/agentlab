package com.agentlab.regulation.domain.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class ProvisionAddressTest {

  @Test
  void shouldReadAsTheActTheArticleAndItsLabels() {
    // given
    var article = ProvisionAddress.ofArticle("mica", "36");

    // when
    var point = article.child("1").child("a");

    // then
    assertThat(point).hasToString("mica:36(1)(a)");
  }

  @Test
  void shouldHaveTheProvisionAboveItAsParent() {
    // given
    var point = new ProvisionAddress("mica", "110a", List.of("1", "a"));

    // when
    var parent = point.parent();

    // then
    assertThat(parent).contains(new ProvisionAddress("mica", "110a", List.of("1")));
  }

  @Test
  void shouldHaveNoParentWhenItIsAnArticle() {
    // given
    var article = ProvisionAddress.ofArticle("mica", "36");

    // when
    var parent = article.parent();

    // then
    assertThat(parent).isEmpty();
  }
}
