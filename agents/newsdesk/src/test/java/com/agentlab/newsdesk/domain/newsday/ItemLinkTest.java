package com.agentlab.newsdesk.domain.newsday;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ItemLinkTest {

  @ParameterizedTest
  @CsvSource({
    "https://a.example/x, https://a.example/x",
    "https://a.example/x?utm_source=rss&utm_medium=rss, https://a.example/x",
    "https://a.example/x?id=7&utm_source=rss&page=2#top, https://a.example/x?id=7&page=2#top",
    "https://a.example/x?UTM_Source=rss#top, https://a.example/x#top",
    "https://a.example/x?utmost=1&b, https://a.example/x?utmost=1&b",
    "https://a.example/x#a?utm_source=rss, https://a.example/x#a?utm_source=rss",
    "HTTP://A.example/X/, HTTP://A.example/X/",
    "https://a.example/x?, https://a.example/x?"
  })
  void shouldRemoveOnlyTrackingParameters(String raw, String normalised) {
    // when
    var link = ItemLink.parse(raw);

    // then
    assertThat(link).hasValue(new ItemLink(normalised));
  }

  @Test
  void shouldIgnoreWhitespaceAroundLink() {
    // when
    var link = ItemLink.parse("\n  https://a.example/x\t");

    // then
    assertThat(link).hasValue(new ItemLink("https://a.example/x"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "/news/x", "javascript:alert(1)", "https://", "https://a b"})
  void shouldRejectLinkThatIsNotAbsoluteHttp(String raw) {
    // when
    var link = ItemLink.parse(raw);

    // then
    assertThat(link).isEmpty();
  }
}
