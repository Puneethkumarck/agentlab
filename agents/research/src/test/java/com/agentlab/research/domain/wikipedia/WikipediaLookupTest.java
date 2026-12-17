package com.agentlab.research.domain.wikipedia;

import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_REVISION;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_SOURCE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_TITLE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_URL;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.WIKIPEDIA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.report.WikipediaSource;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WikipediaLookupTest {

  @Mock private WikipediaProvider provider;

  @Test
  void shouldReadPageAsBoundedExtractWithSource() {
    // given
    given(provider.name()).willReturn(WIKIPEDIA);
    given(provider.page("Lisbon Oceanarium")).willReturn(OCEANARIUM);
    var lookup = new WikipediaLookup(provider);

    // when
    var page = lookup.read("Lisbon Oceanarium", 30);

    // then
    assertThat(page)
        .isEqualTo(
            new PageRead(
                OCEANARIUM_SOURCE, new WikipediaExtract("The Lisbon Oceanarium opened.", true)));
  }

  @Test
  void shouldSearchByTrimmedQuery() {
    // given
    var hits = List.of(new WikipediaHit("Lisbon Oceanarium", "an aquarium in Lisbon"));
    given(provider.search("Lisbon Oceanarium")).willReturn(hits);
    var lookup = new WikipediaLookup(provider);

    // when
    var result = lookup.search("  Lisbon Oceanarium ");

    // then
    assertThat(result).isEqualTo(hits);
  }

  @Test
  void shouldRejectBlankQueryWithoutSearching() {
    // given
    var lookup = new WikipediaLookup(provider);

    // when/then
    assertThatThrownBy(() -> lookup.search(" "))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("query must not be blank");
    then(provider).shouldHaveNoInteractions();
  }

  @Test
  void shouldRejectMissingQueryWithoutSearching() {
    // given
    var lookup = new WikipediaLookup(provider);

    // when/then
    assertThatThrownBy(() -> lookup.search(null))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("query must not be blank");
    then(provider).shouldHaveNoInteractions();
  }

  @Test
  void shouldRejectTitleNamingSeveralPages() {
    // given
    var lookup = new WikipediaLookup(provider);

    // when/then
    assertThatThrownBy(() -> lookup.read("Lisbon|Porto", 100))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("\"Lisbon|Porto\" is not a valid Wikipedia article title");
    then(provider).shouldHaveNoInteractions();
  }

  @Test
  void shouldStampSourceWithArticleFetchTimeNotReadTime() {
    // given
    var fetchedEarlier = Instant.parse("2026-12-17T08:00:00Z");
    var cached =
        new WikipediaArticle(
            OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, "Short.", fetchedEarlier);
    given(provider.name()).willReturn(WIKIPEDIA);
    given(provider.page(OCEANARIUM_TITLE)).willReturn(cached);

    // when
    var page = new WikipediaLookup(provider).read(OCEANARIUM_TITLE, 100);

    // then
    assertThat(page.source())
        .isEqualTo(
            new WikipediaSource(
                WIKIPEDIA, OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, fetchedEarlier));
  }

  @Test
  void shouldRejectBlankTitleWithoutReading() {
    // given
    var lookup = new WikipediaLookup(provider);

    // when/then
    assertThatThrownBy(() -> lookup.read("", 100))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("title must not be blank");
    then(provider).shouldHaveNoInteractions();
  }
}
