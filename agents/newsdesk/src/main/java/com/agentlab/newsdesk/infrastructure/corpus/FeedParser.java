package com.agentlab.newsdesk.infrastructure.corpus;

import static java.util.stream.Collectors.joining;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.newsday.CapturedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class FeedParser {

  private static final Pattern WEEKDAY = Pattern.compile("^\\p{Alpha}+,\\s*");
  private static final Pattern SHORT_YEAR = Pattern.compile("^(\\d{1,2} \\p{Alpha}{3}) (\\d{2}) ");
  private static final Set<String> CONTAINERS = Set.of("item", "description");
  private static final DateTimeFormatter PUBLISH_TIME =
      new DateTimeFormatterBuilder()
          .appendOptional(DateTimeFormatter.RFC_1123_DATE_TIME)
          .appendOptional(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
          .toFormatter(Locale.ROOT)
          .withResolverStyle(ResolverStyle.STRICT);

  private final CorpusProperties properties;

  List<CapturedItem> parse(InputStream body) throws IOException {
    return Jsoup.parse(body, null, "", Parser.xmlParser()).getElementsByTag("item").stream()
        .flatMap(item -> read(item).stream())
        .toList();
  }

  private Optional<CapturedItem> read(Element item) {
    return field(item, "link")
        .map(Element::text)
        .flatMap(ItemLink::parse)
        .map(link -> new CapturedItem(link, title(item), teaser(item), publishTime(item, link)));
  }

  private static Optional<Element> field(Element item, String name) {
    return item.getElementsByTag(name).stream().filter(field -> belongsTo(item, field)).findFirst();
  }

  private static boolean belongsTo(Element item, Element field) {
    return field.parents().stream()
        .takeWhile(parent -> !parent.equals(item))
        .noneMatch(parent -> CONTAINERS.contains(parent.tagName()));
  }

  private static String title(Element item) {
    return field(item, "title")
        .map(title -> Parser.unescapeEntities(title.text(), false))
        .orElse("");
  }

  private String teaser(Element item) {
    return field(item, "description")
        .map(FeedParser::markup)
        .map(markup -> cut(Jsoup.parse(markup).text()))
        .orElse("");
  }

  private static String markup(Element description) {
    return description.childNodes().stream()
        .map(node -> node instanceof TextNode text ? text.getWholeText() : node.outerHtml())
        .collect(joining());
  }

  private String cut(String text) {
    var length = text.codePointCount(0, text.length());
    return length <= properties.teaserMaxChars()
        ? text
        : text.substring(0, text.offsetByCodePoints(0, properties.teaserMaxChars())).strip();
  }

  private static @Nullable Instant publishTime(Element item, ItemLink link) {
    return field(item, "pubDate")
        .or(() -> field(item, "dc:date"))
        .map(Element::text)
        .flatMap(date -> instant(date, link))
        .orElse(null);
  }

  private static Optional<Instant> instant(String date, ItemLink link) {
    try {
      var withoutWeekday = WEEKDAY.matcher(date.strip()).replaceFirst("");
      var withFullYear = SHORT_YEAR.matcher(withoutWeekday).replaceFirst("$1 20$2 ");
      return Optional.of(PUBLISH_TIME.parse(withFullYear, Instant::from));
    } catch (DateTimeException unreadable) {
      log.warn("Publish date is unreadable, item counts as undated link={}", link.value());
      return Optional.empty();
    }
  }
}
