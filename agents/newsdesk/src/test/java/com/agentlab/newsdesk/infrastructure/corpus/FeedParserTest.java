package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.ITEM_LINK;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.body;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.itemDated;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.itemDescribed;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.itemTitled;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.rss;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.newsday.CapturedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FeedParserTest {

  private static final int TEASER_MAX_CHARS = 20;
  private static final ItemLink LINK = new ItemLink(ITEM_LINK);

  private final FeedParser parser =
      new FeedParser(new CorpusProperties(Path.of("unused"), TEASER_MAX_CHARS));

  @Test
  void shouldReadRss2Item() throws IOException {
    // given
    var feed =
        rss(
            """
            <item>
              <title><![CDATA[Bank & coin]]></title>
              <guid isPermaLink="false">n-1</guid>
              <link><![CDATA[https://news.example/item?utm_source=rss&utm_medium=rss]]></link>
              <pubDate>Tue, 12 May 2026 10:00:00 GMT</pubDate>
              <description><![CDATA[<p>It opened.</p>]]></description>
            </item>
            """);

    // when
    var items = parser.parse(body(feed));

    // then
    assertThat(items)
        .containsExactly(
            new CapturedItem(
                LINK, "Bank & coin", "It opened.", Instant.parse("2026-05-12T10:00:00Z")));
  }

  @Test
  void shouldReadRss1Item() throws IOException {
    // given
    var feed =
        """
        <?xml version="1.0" encoding="utf-8"?>
        <rdf:RDF xmlns="http://purl.org/rss/1.0/" xmlns:dc="http://purl.org/dc/elements/1.1/"
            xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
          <channel rdf:about="https://news.example/rss"><title>Feed</title>
            <items><rdf:Seq><rdf:li rdf:resource="https://news.example/item"/></rdf:Seq></items>
          </channel>
          <item rdf:about="https://news.example/item"><title>Release</title>
            <link>https://news.example/item</link><description>A release.</description>
            <dc:title>Other title</dc:title><dc:date>2026-05-12T00:00:00Z</dc:date></item>
        </rdf:RDF>
        """;

    // when
    var items = parser.parse(body(feed));

    // then
    assertThat(items)
        .containsExactly(
            new CapturedItem(LINK, "Release", "A release.", Instant.parse("2026-05-12T00:00:00Z")));
  }

  @Test
  void shouldDecodeWindows1252Feed() throws IOException {
    // given
    var feed =
        "<?xml version=\"1.0\" encoding=\"Windows-1252\" ?><rss><channel><item><title>The bank’s"
            + " rule</title><link>https://news.example/item</link></item></channel></rss>";

    // when
    var items =
        parser.parse(new ByteArrayInputStream(feed.getBytes(Charset.forName("windows-1252"))));

    // then
    assertThat(items).containsExactly(new CapturedItem(LINK, "The bank’s rule", "", null));
  }

  @Nested
  class MalformedMarkupTests {

    @Test
    void shouldReadItemsWhenMarkupIsNotWellFormed() throws IOException {
      // given
      var feed =
          """
          <rss><channel>
          <item><title>One</title><link>https://news.example/1</link>
            <media:content url="https://news.example/1.png?w=4&quality=8" /></item>
          <item><title>Two</title><link>https://news.example/2</link>
            <description><p>Fees & <b>more<br></p></description></item>
          <item><title>Three</title><media:content url="x"><link>https://news.example/3</link></item>
          <item><title>Four</title><link>https://news.example/4</link><description>Cut of\
          """;

      // when
      var items = parser.parse(body(feed));

      // then
      assertThat(items)
          .containsExactly(
              new CapturedItem(new ItemLink("https://news.example/1"), "One", "", null),
              new CapturedItem(new ItemLink("https://news.example/2"), "Two", "Fees & more", null),
              new CapturedItem(new ItemLink("https://news.example/3"), "Three", "", null),
              new CapturedItem(new ItemLink("https://news.example/4"), "Four", "Cut of", null));
    }

    @Test
    void shouldNotBorrowFieldsFromNextItemOrDescription() throws IOException {
      // given
      var feed =
          """
          <rss><channel>
          <item><title>No link</title>
          <item><title>One</title><link>https://news.example/1</link>
          <item><link>https://news.example/2</link>
            <description><svg><title>Inner</title></svg>Text</description>
            <pubDate>Tue, 12 May 2026 10:00:00 GMT</pubDate></item>
          """;

      // when
      var items = parser.parse(body(feed));

      // then
      assertThat(items)
          .containsExactly(
              new CapturedItem(new ItemLink("https://news.example/1"), "One", "", null),
              new CapturedItem(
                  new ItemLink("https://news.example/2"),
                  "",
                  "Inner Text",
                  Instant.parse("2026-05-12T10:00:00Z")));
    }

    @ParameterizedTest
    @ValueSource(
        strings = {"", "Too Many Requests", "<!DOCTYPE html><html><body><p>Hi<br></body></html>"})
    void shouldYieldNoItemsWhenBodyIsNotFeed(String text) throws IOException {
      // when
      var items = parser.parse(body(text));

      // then
      assertThat(items).isEmpty();
    }

    @Test
    void shouldDropItemWithoutAbsoluteLink() throws IOException {
      // given
      var feed =
          rss(
              "<item><title>None</title></item>"
                  + "<item><title>Relative</title><link>/item</link></item>"
                  + "<item><title>Kept</title><link>https://news.example/item</link></item>");

      // when
      var items = parser.parse(body(feed));

      // then
      assertThat(items).containsExactly(new CapturedItem(LINK, "Kept", "", null));
    }
  }

  @Nested
  class PublishTimeTests {

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = {
          "Tue, 12 May 2026 10:00:00 GMT|2026-05-12T10:00:00Z",
          "Tue, 12 May 2026 10:00:00 +0000|2026-05-12T10:00:00Z",
          "Tue, 12 May 2026 10:00:00 -0500|2026-05-12T15:00:00Z",
          "11 May 2026 20:30:00 -0500|2026-05-12T01:30:00Z",
          "2 May 2026 09:05 +0200|2026-05-02T07:05:00Z",
          "Fri, 12 May 2026 10:00:00 GMT|2026-05-12T10:00:00Z",
          "12 May 26 10:00:00 GMT|2026-05-12T10:00:00Z",
          "2026-05-12T01:00:00+02:00|2026-05-11T23:00:00Z"
        })
    void shouldConvertPublishTimeToUtc(String date, Instant publishedAt) throws IOException {
      // when
      var items = parser.parse(body(itemDated(date)));

      // then
      assertThat(items).containsExactly(new CapturedItem(LINK, "Item", "", publishedAt));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "yesterday", "12/05/2026", "30 Feb 2026 10:00:00 GMT"})
    void shouldLeaveItemUndatedWhenDateIsUnreadable(String date) throws IOException {
      // when
      var items = parser.parse(body(itemDated(date)));

      // then
      assertThat(items).containsExactly(new CapturedItem(LINK, "Item", "", null));
    }
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "How the &lt;script&gt; tag works|How the <script> tag works",
        "Bank&amp;#8217;s rule|Bank’s rule",
        "<![CDATA[Fees &amp; limits]]>|Fees & limits",
        "Fees <b>rise</b>|Fees rise"
      })
  void shouldKeepEveryWordOfTitle(String raw, String title) throws IOException {
    // when
    var items = parser.parse(body(itemTitled(raw)));

    // then
    assertThat(items).containsExactly(new CapturedItem(LINK, title, "", null));
  }

  @Nested
  class TeaserTests {

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = {
          "Plain text|Plain text",
          "&lt;p&gt;One &amp;amp; two&lt;/p&gt;|One & two",
          "<![CDATA[<img src=\"x.png\"><p>One &#8217;</p>]]>|One ’",
          "<![CDATA[<style>p{}</style><script>go()</script>Text]]>|Text",
          "exactly twenty chars|exactly twenty chars",
          "exactly twenty chars and more|exactly twenty chars",
          "nineteen characters and more|nineteen characters",
          "nineteen characters💶💶|nineteen characters💶"
        })
    void shouldRemoveMarkupAndCutToConfiguredLength(String description, String teaser)
        throws IOException {
      // when
      var items = parser.parse(body(itemDescribed(description)));

      // then
      assertThat(items).containsExactly(new CapturedItem(LINK, "Item", teaser, null));
    }
  }
}
