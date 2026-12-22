package com.agentlab.regulation.domain.corpus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

  @Test
  void shouldReadBackWhatItWrites() {
    // given
    var point = new ProvisionAddress("mica", "110a", List.of("1", "a", "ii"));

    // when
    var parsed = ProvisionAddress.parse(point.toString());

    // then
    assertThat(parsed).isEqualTo(point);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "mica", "mica:", ":36", "mica:36(1", "mica:36(1)a", "mica:36()"})
  void shouldRefuseWhatIsNoAddress(String text) {
    // when
    var thrown = catchThrowable(() -> ProvisionAddress.parse(text));

    // then
    assertThat(thrown).isInstanceOf(ActMalformedException.class);
  }

  @Test
  void shouldReadAnAddressSomeoneElseWrote() {
    // when
    var read = ProvisionAddress.read(" mica:36(1)(a) ");

    // then
    assertThat(read).contains(new ProvisionAddress("mica", "36", List.of("1", "a")));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"", "Article 3", "MiCA Art. 36(1)", "mica:36(1", "mica:3\0(1)", "mica:3(\0)"})
  void shouldReadNothingFromWhatIsNoAddress(String text) {
    // when
    var read = ProvisionAddress.read(text);

    // then
    assertThat(read).isEmpty();
  }

  @Test
  void shouldWriteItsPinpointWithTheActsShortName() {
    // given
    var point = new ProvisionAddress("mica", "36", List.of("1", "a"));

    // when
    var pinpoint = point.pinpointIn("MiCA");

    // then
    assertThat(pinpoint).isEqualTo("MiCA Art. 36(1)(a)");
  }
}
