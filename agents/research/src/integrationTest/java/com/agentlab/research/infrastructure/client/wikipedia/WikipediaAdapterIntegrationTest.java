package com.agentlab.research.infrastructure.client.wikipedia;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_EXTRACT;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_REVISION;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_TITLE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_URL;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.OCEANARIUM_PAGE;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.article;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.hit;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.missing;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.exceptions.WikipediaClientException;
import com.agentlab.research.domain.exceptions.WikipediaPageNotFoundException;
import com.agentlab.research.domain.exceptions.WikipediaResponseException;
import com.agentlab.research.domain.exceptions.WikipediaServerException;
import com.agentlab.research.domain.wikipedia.WikipediaArticle;
import com.agentlab.research.domain.wikipedia.WikipediaHit;
import com.agentlab.research.domain.wikipedia.WikipediaProvider;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class WikipediaAdapterIntegrationTest extends WikipediaClientIntegrationTest {

  private static final Duration RATE_LIMIT_DELAY = Duration.ofMillis(600);
  private static final Duration POLL_INTERVAL = Duration.ofMillis(10);
  private static final Duration POLL_MARGIN = Duration.ofMillis(100);

  private final WikipediaStubs stubs = new WikipediaStubs(SharedWireMock.server());

  @Autowired private WikipediaProvider adapter;

  @DynamicPropertySource
  static void wikipedia(DynamicPropertyRegistry registry) {
    registry.add(
        "application.clients.wikipedia.url",
        () -> SharedWireMock.baseUrl() + WikipediaStubs.BASE_PATH);
    registry.add("application.clients.wikipedia.connect-timeout", () -> "2s");
    registry.add("application.clients.wikipedia.read-timeout", () -> "1s");
    registry.add(
        "application.clients.wikipedia.rate-limit-delay", () -> RATE_LIMIT_DELAY.toMillis() + "ms");
    registry.add("application.clients.wikipedia.rate-limit-max-wait", () -> "2s");
    registry.add("application.clients.wikipedia.search-limit", () -> 5);
  }

  @BeforeEach
  void resetWireMock() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldSearchAndStripSnippetMarkup() {
    // given
    stubs.stubSearch(
        "Lisbon Oceanarium",
        hit(
            OCEANARIUM_TITLE,
            "The <span class=\\\"searchmatch\\\">Lisbon</span> Oceanarium is an aquarium"));

    // when
    var hits = adapter.search("Lisbon Oceanarium");

    // then
    assertThat(hits)
        .isEqualTo(
            List.of(new WikipediaHit(OCEANARIUM_TITLE, "The Lisbon Oceanarium is an aquarium")));
  }

  @Test
  void shouldReadPageWithUrlAndRevision() {
    // given
    stubs.stubPage(
        OCEANARIUM_TITLE,
        article(OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, OCEANARIUM_EXTRACT));

    // when
    var page = adapter.page(OCEANARIUM_TITLE);

    // then
    assertThat(page).isEqualTo(OCEANARIUM);
  }

  @Test
  void shouldNotFindMissingPage() {
    // given
    stubs.stubPage("Atlantis Aquarium", missing("Atlantis Aquarium"));

    // when/then
    assertThatThrownBy(() -> adapter.page("Atlantis Aquarium"))
        .isInstanceOf(WikipediaPageNotFoundException.class)
        .hasMessage("English Wikipedia has no page titled Atlantis Aquarium");
  }

  @Test
  void shouldRetryServerErrorThenFail() {
    // given
    stubs.stubPage(OCEANARIUM_TITLE, aResponse().withStatus(503));

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaServerException.class)
        .hasMessage("Wikipedia is unavailable for the page request");
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(3);
  }

  @Test
  void shouldRejectWithoutRetryOnClientError() {
    // given
    stubs.stubPage(OCEANARIUM_TITLE, aResponse().withStatus(400).withBody("bad"));

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaClientException.class)
        .hasMessage("Wikipedia rejected the page request with status 400");
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(1);
  }

  @Test
  void shouldTreatReadTimeoutAsServerFailure() {
    // given
    stubs.stubPage(OCEANARIUM_TITLE, okJson("{\"query\":{\"pages\":[]}}").withFixedDelay(1500));

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaServerException.class);
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(3);
  }

  @Test
  void shouldRejectPageWithoutRevision() {
    // given
    stubs.stubPage(
        OCEANARIUM_TITLE,
        okJson(
            "{\"query\":{\"pages\":[{\"title\":\"Lisbon Oceanarium\",\"fullurl\":\"u\",\"extract\":\"t\"}]}}"));

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaResponseException.class)
        .hasMessage(
            "Wikipedia sent an unusable response to the page request: page without url, text or revision");
  }

  @Test
  void shouldRejectUnreadableBody() {
    // given
    stubs.stubPage(OCEANARIUM_TITLE, okJson("{not json"));

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaResponseException.class)
        .hasMessage("Wikipedia sent an unusable response to the page request: unreadable body");
  }

  @Test
  void shouldSendPlusSignInTitleEncoded() {
    // given
    stubs.stubPage(
        "C++", article("C++", "https://en.wikipedia.org/wiki/C%2B%2B", 42L, "A language."));

    // when
    var page = adapter.page("C++");

    // then
    assertThat(page)
        .isEqualTo(
            new WikipediaArticle(
                "C++", "https://en.wikipedia.org/wiki/C%2B%2B", 42L, "A language.", FETCHED_AT));
  }

  @Test
  void shouldSendBracesInQueryAsText() {
    // given
    stubs.stubSearch("JSON {key}", hit("JSON", "a data format"));

    // when
    var hits = adapter.search("JSON {key}");

    // then
    assertThat(hits).isEqualTo(List.of(new WikipediaHit("JSON", "a data format")));
  }

  @Test
  void shouldDecodeEntitiesInSnippet() {
    // given
    stubs.stubSearch("Expo", hit("Expo '98", "built for Expo &#039;98 &lt;Lisbon&gt; &amp; more"));

    // when
    var hits = adapter.search("Expo");

    // then
    assertThat(hits)
        .isEqualTo(List.of(new WikipediaHit("Expo '98", "built for Expo '98 <Lisbon> & more")));
  }

  @Test
  void shouldRejectInvalidTitle() {
    // given
    stubs.stubPage(
        "<Lisbon>",
        okJson(
            "{\"query\":{\"pages\":[{\"title\":\"<Lisbon>\",\"invalidreason\":\"bad\",\"invalid\":true}]}}"));

    // when/then
    assertThatThrownBy(() -> adapter.page("<Lisbon>"))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("\"<Lisbon>\" is not a valid Wikipedia article title");
  }

  @Test
  void shouldRetryRateLimitThenFailAsUnavailable() {
    // given
    stubs.stubPage(OCEANARIUM_TITLE, aResponse().withStatus(429));

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaServerException.class)
        .hasMessage("Wikipedia is unavailable for the page request");
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(3);
  }

  @Test
  void shouldIdentifyWithProjectAndContactUrl() {
    // given
    stubs.stubSearch("Lisbon Oceanarium", hit(OCEANARIUM_TITLE, "an aquarium"));

    // when
    adapter.search("Lisbon Oceanarium");

    // then
    assertThat(stubs.userAgents())
        .containsExactly("AgentLabResearchBot/0.1 (https://github.com/Puneethkumarck/agentlab)");
  }

  @Test
  void shouldWaitRetryAfterSecondsThenReadPage() {
    // given
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429).withHeader("Retry-After", "1"),
        OCEANARIUM_PAGE);

    // when
    var page = CompletableFuture.supplyAsync(() -> adapter.page(OCEANARIUM_TITLE));

    // then
    await()
        .pollInterval(POLL_INTERVAL)
        .during(Duration.ofSeconds(1).minus(POLL_MARGIN))
        .atMost(Duration.ofSeconds(5))
        .until(() -> stubs.pageRequestCount(OCEANARIUM_TITLE) == 1);
    assertThat(page).succeedsWithin(Duration.ofSeconds(5)).isEqualTo(OCEANARIUM);
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(2);
  }

  @Test
  void shouldWaitRetryAfterDate() {
    // given
    var retryAt =
        DateTimeFormatter.RFC_1123_DATE_TIME.format(
            FIXED_CLOCK.instant().plusSeconds(1).atOffset(ZoneOffset.UTC));
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429).withHeader("Retry-After", retryAt),
        OCEANARIUM_PAGE);

    // when
    var page = CompletableFuture.supplyAsync(() -> adapter.page(OCEANARIUM_TITLE));

    // then
    await()
        .pollInterval(POLL_INTERVAL)
        .during(Duration.ofSeconds(1).minus(POLL_MARGIN))
        .atMost(Duration.ofSeconds(5))
        .until(() -> stubs.pageRequestCount(OCEANARIUM_TITLE) == 1);
    assertThat(page).succeedsWithin(Duration.ofSeconds(5)).isEqualTo(OCEANARIUM);
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(2);
  }

  @Test
  void shouldFailAtOnceWhenRetryAfterExceedsMaxWait() {
    // given
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429).withHeader("Retry-After", "3"),
        OCEANARIUM_PAGE);

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaServerException.class)
        .hasMessage("Wikipedia is unavailable for the page request");
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(1);
  }

  @Test
  void shouldWaitRateLimitDelayWithoutRetryAfter() {
    // given
    stubs.stubPageInSequence(OCEANARIUM_TITLE, aResponse().withStatus(429), OCEANARIUM_PAGE);

    // when
    var page = CompletableFuture.supplyAsync(() -> adapter.page(OCEANARIUM_TITLE));

    // then
    await()
        .pollInterval(POLL_INTERVAL)
        .during(RATE_LIMIT_DELAY.minus(POLL_MARGIN))
        .atMost(Duration.ofSeconds(5))
        .until(() -> stubs.pageRequestCount(OCEANARIUM_TITLE) == 1);
    assertThat(page).succeedsWithin(Duration.ofSeconds(5)).isEqualTo(OCEANARIUM);
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(2);
  }

  @Test
  void shouldTreatUnusableRetryAfterAsAbsent() {
    // given
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429).withHeader("Retry-After", "soon"),
        OCEANARIUM_PAGE);

    // when
    var page = CompletableFuture.supplyAsync(() -> adapter.page(OCEANARIUM_TITLE));

    // then
    await()
        .pollInterval(POLL_INTERVAL)
        .during(RATE_LIMIT_DELAY.minus(POLL_MARGIN))
        .atMost(Duration.ofSeconds(5))
        .until(() -> stubs.pageRequestCount(OCEANARIUM_TITLE) == 1);
    assertThat(page).succeedsWithin(Duration.ofSeconds(5)).isEqualTo(OCEANARIUM);
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(2);
  }

  @Test
  void shouldStopAfterThreeAttemptsAcrossMixedFailures() {
    // given
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429),
        aResponse().withStatus(503),
        aResponse().withStatus(429),
        OCEANARIUM_PAGE);

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaServerException.class)
        .hasMessage("Wikipedia is unavailable for the page request");
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(3);
  }

  @Test
  void shouldDoubleRateLimitDelayPerRetry() {
    // given
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429),
        aResponse().withStatus(429),
        OCEANARIUM_PAGE);

    // when
    var page = CompletableFuture.supplyAsync(() -> adapter.page(OCEANARIUM_TITLE));

    // then
    await()
        .pollInterval(POLL_INTERVAL)
        .during(RATE_LIMIT_DELAY.minus(POLL_MARGIN))
        .atMost(Duration.ofSeconds(5))
        .until(() -> stubs.pageRequestCount(OCEANARIUM_TITLE) == 1);
    await()
        .pollInterval(POLL_INTERVAL)
        .during(RATE_LIMIT_DELAY.multipliedBy(2).minus(POLL_MARGIN))
        .atMost(Duration.ofSeconds(5))
        .until(() -> stubs.pageRequestCount(OCEANARIUM_TITLE) == 2);
    assertThat(page).succeedsWithin(Duration.ofSeconds(5)).isEqualTo(OCEANARIUM);
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(3);
  }

  @Test
  void shouldFailAtOnceWhenRetryAfterOverflowsSeconds() {
    // given
    stubs.stubPageInSequence(
        OCEANARIUM_TITLE,
        aResponse().withStatus(429).withHeader("Retry-After", "99999999999999999999"),
        OCEANARIUM_PAGE);

    // when/then
    assertThatThrownBy(() -> adapter.page(OCEANARIUM_TITLE))
        .isInstanceOf(WikipediaServerException.class)
        .hasMessage("Wikipedia is unavailable for the page request");
    assertThat(stubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(1);
  }
}
