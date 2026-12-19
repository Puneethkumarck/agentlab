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
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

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
  private static final DateTimeFormatter PUBLISH_TIME =
      new DateTimeFormatterBuilder()
          .appendOptional(DateTimeFormatter.RFC_1123_DATE_TIME)
          .appendOptional(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
          .toFormatter(Locale.ROOT);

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
        .map(link ->
            new CapturedItem(
                link,
                plainText(item, "title"),
                teaser(plainText(item, "description")),
                publishTime(item)));
  }

  private static Optional<Element> field(Element item, String name) {
    return Stream.concat(
            item.children().stream().filter(child -> child.tagName().equals(name)),
            item.getElementsByTag(name).stream())
        .findFirst();
  }

  private static String plainText(Element item, String name) {
    return field(item, name)
        .map(FeedParser::markup)
        .map(Jsoup::parse)
        .map(Element::text)
        .orElse("");
  }

  private static String markup(Element field) {
    return field.childNodes().stream()
        .map(node -> node instanceof TextNode text ? text.getWholeText() : node.outerHtml())
        .collect(joining());
  }

  private String teaser(String text) {
    var length = text.codePointCount(0, text.length());
    return length <= properties.teaserMaxChars()
        ? text
        : text.substring(0, text.offsetByCodePoints(0, properties.teaserMaxChars())).strip();
  }

  private static @Nullable Instant publishTime(Element item) {
    return field(item, "pubDate")
        .or(() -> field(item, "dc:date"))
        .map(Element::text)
        .flatMap(FeedParser::instant)
        .orElse(null);
  }

  private static Optional<Instant> instant(String date) {
    try {
      var withoutWeekday = WEEKDAY.matcher(date.strip()).replaceFirst("");
      return Optional.of(PUBLISH_TIME.parse(withoutWeekday, Instant::from));
    } catch (DateTimeException unreadable) {
      log.warn("Publish date is unreadable, item is undated reason={}", unreadable.getMessage());
      return Optional.empty();
    }
  }
}
