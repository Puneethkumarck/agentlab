package com.agentlab.newsdesk.test.fixtures;

import static java.nio.charset.StandardCharsets.UTF_8;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

@NoArgsConstructor(access = PRIVATE)
public final class FeedBodyFixtures {

  public static final String ITEM_LINK = "https://news.example/item";

  public static InputStream body(String text) {
    return new ByteArrayInputStream(text.getBytes(UTF_8));
  }

  public static String rss(String items) {
    return """
    <?xml version="1.0" encoding="UTF-8"?>
    <rss version="2.0"><channel><title>Feed</title><link>https://news.example/</link>
    <pubDate>Mon, 11 May 2026 09:00:00 GMT</pubDate>%s</channel></rss>
    """
        .formatted(items);
  }

  public static String itemDated(String date) {
    return rss(
        "<item><title>Item</title><link>%s</link><pubDate>%s</pubDate></item>"
            .formatted(ITEM_LINK, date));
  }

  public static String itemTitled(String title) {
    return rss("<item><title>%s</title><link>%s</link></item>".formatted(title, ITEM_LINK));
  }

  public static String itemDescribed(String description) {
    return rss(
        "<item><title>Item</title><link>%s</link><description>%s</description></item>"
            .formatted(ITEM_LINK, description));
  }
}
