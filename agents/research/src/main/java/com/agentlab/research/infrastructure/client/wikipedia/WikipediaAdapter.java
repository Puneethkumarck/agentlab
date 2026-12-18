package com.agentlab.research.infrastructure.client.wikipedia;

import com.agentlab.research.application.config.ClientProperties;
import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.exceptions.WikipediaClientException;
import com.agentlab.research.domain.exceptions.WikipediaPageNotFoundException;
import com.agentlab.research.domain.exceptions.WikipediaResponseException;
import com.agentlab.research.domain.exceptions.WikipediaServerException;
import com.agentlab.research.domain.wikipedia.WikipediaArticle;
import com.agentlab.research.domain.wikipedia.WikipediaHit;
import com.agentlab.research.domain.wikipedia.WikipediaProvider;
import com.agentlab.research.infrastructure.client.wikipedia.mapper.WikipediaMapper;

import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

@Slf4j
@Component
public class WikipediaAdapter implements WikipediaProvider {

  static final String NAME = "en.wikipedia.org";
  private static final String API = "/w/api.php";
  private static final String SEARCH = "search";
  private static final String PAGE = "page";
  private static final int MAX_RETRY_AFTER_DIGITS = 18;

  private final RestClient restClient;
  private final WikipediaMapper mapper;
  private final int searchLimit;
  private final Clock clock;
  private final WikipediaRetry retry;

  public WikipediaAdapter(
      RestClient.Builder builder,
      ClientProperties properties,
      WikipediaMapper mapper,
      Clock clock) {
    var wikipedia = properties.wikipedia();
    var requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(wikipedia.connectTimeout());
    requestFactory.setReadTimeout(wikipedia.readTimeout());
    this.restClient =
        builder
            .clone()
            .baseUrl(wikipedia.url())
            .defaultHeader(HttpHeaders.USER_AGENT, wikipedia.userAgent())
            .requestFactory(requestFactory)
            .build();
    this.mapper = mapper;
    this.searchLimit = wikipedia.searchLimit();
    this.clock = clock;
    this.retry = new WikipediaRetry(wikipedia.rateLimitDelay(), wikipedia.rateLimitMaxWait());
  }

  @Override
  public String name() {
    return NAME;
  }

  @Override
  @Cacheable("wikipedia-search")
  public List<WikipediaHit> search(String query) {
    return retry.call(() -> searchOnce(query));
  }

  private List<WikipediaHit> searchOnce(String query) {
    var response =
        fetch(
            SEARCH,
            null,
            Map.of("query", query),
            uri ->
                common(uri)
                    .queryParam("list", "search")
                    .queryParam("srsearch", "{query}")
                    .queryParam("srlimit", searchLimit)
                    .queryParam("srprop", "snippet"),
            WikipediaSearchResponse.class);
    if (response == null || response.query() == null || response.query().search() == null) {
      throw WikipediaResponseException.unexpectedResponse(SEARCH, "no search results list");
    }
    return mapper.toHits(response.query().search());
  }

  @Override
  @Cacheable("wikipedia-page")
  public WikipediaArticle page(String title) {
    return retry.call(() -> pageOnce(title));
  }

  private WikipediaArticle pageOnce(String title) {
    var response =
        fetch(
            PAGE,
            title,
            Map.of("title", title),
            uri ->
                common(uri)
                    .queryParam("prop", "extracts|info|revisions")
                    .queryParam("explaintext", 1)
                    .queryParam("inprop", "url")
                    .queryParam("rvprop", "ids")
                    .queryParam("redirects", 1)
                    .queryParam("titles", "{title}"),
            WikipediaPageResponse.class);
    var pages = response == null || response.query() == null ? null : response.query().pages();
    if (pages == null || pages.size() != 1) {
      throw WikipediaResponseException.unexpectedResponse(PAGE, "not exactly one page");
    }
    var page = pages.getFirst();
    if (Boolean.TRUE.equals(page.invalid()) || Boolean.TRUE.equals(page.special())) {
      throw InvalidToolArgumentException.invalidTitle(title);
    }
    if (Boolean.TRUE.equals(page.missing())) {
      log.info("Wikipedia has no page title={}", title);
      throw WikipediaPageNotFoundException.forTitle(title);
    }
    if (page.title() == null
        || page.fullurl() == null
        || page.extract() == null
        || page.revisions() == null
        || page.revisions().isEmpty()) {
      throw WikipediaResponseException.unexpectedResponse(
          PAGE, "page without url, text or revision");
    }
    return mapper.toArticle(
        page.title(),
        page.fullurl(),
        page.revisions().getFirst().revid(),
        page.extract(),
        clock.instant());
  }

  private static UriBuilder common(UriBuilder uri) {
    return uri.path(API)
        .queryParam("action", "query")
        .queryParam("format", "json")
        .queryParam("formatversion", 2);
  }

  private <T> @Nullable T fetch(
      String request,
      @Nullable String title,
      Map<String, String> variables,
      Function<UriBuilder, UriBuilder> uri,
      Class<T> type) {
    try {
      return restClient
          .get()
          .uri(builder -> uri.apply(builder).build(variables))
          .retrieve()
          .body(type);
    } catch (HttpClientErrorException.TooManyRequests exception) {
      log.warn("Wikipedia rate-limited request={}", request);
      throw WikipediaServerException.rateLimited(
          request, retryAfter(exception.getResponseHeaders()), exception);
    } catch (HttpClientErrorException exception) {
      if (title != null && exception.getStatusCode().value() == 404) {
        log.info("Wikipedia has no page title={}", title);
        throw WikipediaPageNotFoundException.forTitle(title);
      }
      log.info(
          "Wikipedia rejected request={} status={}", request, exception.getStatusCode().value());
      throw WikipediaClientException.of(request, exception.getStatusCode().value());
    } catch (HttpServerErrorException | ResourceAccessException exception) {
      log.error("Wikipedia failed request={}", request, exception);
      throw WikipediaServerException.of(request, exception);
    } catch (RestClientException exception) {
      log.error("Wikipedia sent an unreadable body request={}", request, exception);
      throw WikipediaResponseException.unexpectedResponse(request, "unreadable body");
    }
  }

  private @Nullable Duration retryAfter(@Nullable HttpHeaders headers) {
    var value = headers == null ? null : headers.getFirst(HttpHeaders.RETRY_AFTER);
    if (value == null || value.isBlank()) {
      return null;
    }
    var text = value.strip();
    try {
      if (text.chars().allMatch(Character::isDigit)) {
        return text.length() > MAX_RETRY_AFTER_DIGITS
            ? Duration.ofSeconds(Long.MAX_VALUE)
            : Duration.ofSeconds(Long.parseLong(text));
      }
      var until = ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
      var wait = Duration.between(clock.instant(), until);
      return wait.isNegative() ? null : wait;
    } catch (DateTimeParseException unusable) {
      log.info("Wikipedia sent an unusable Retry-After value={}", text);
      return null;
    }
  }
}
