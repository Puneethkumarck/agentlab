package com.agentlab.newsdesk.infrastructure.client.slack;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.digestOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyLinking;
import static com.agentlab.newsdesk.test.fixtures.SlackBlockTexts.texts;
import static java.util.Collections.nCopies;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.message.DigestMessage;

import com.slack.api.model.block.SectionBlock;
import com.slack.api.model.block.composition.PlainTextObject;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DigestBlocksTest {

  private static final LocalDate DAY = LocalDate.parse("2026-02-10");

  @Test
  void shouldShowTheDayEachStoryAndWhatDidNotFit() {
    // given
    var story = storyLinking("A bank moved money.", "https://a.test/1", "http://b.test/2?x=1&y=2");

    // when
    var texts =
        texts(DigestBlocks.of(new DigestMessage.Stories(DAY, digestOf(2, story), List.of())));

    // then
    assertThat(texts)
        .containsExactly(
            "Stablecoin news of 10 February 2026",
            "*Regulation* · Stablecoin, Onchain payments",
            "A bank moved money.",
            "<https://a.test/1|tollgate> · <http://b.test/2?x=1&amp;y=2|tollgate>",
            "2 more stories did not fit.");
  }

  @ParameterizedTest
  @CsvSource({"1, false, 1 more story did not fit.", "3, true, About 3 more stories did not fit."})
  void shouldSayHowSureItIsOfWhatDidNotFit(int count, boolean approximate, String expected) {
    // given
    var digest = new Digest(List.of(), count, approximate);

    // when
    var texts = texts(DigestBlocks.of(new DigestMessage.Stories(DAY, digest, List.of())));

    // then
    assertThat(texts).last().isEqualTo(expected);
  }

  @Test
  void shouldShowASummaryAsPlainEscapedText() {
    // given
    var story = storyLinking("<!channel> *R&D* <@U012AB3CD> <https://e.test|Read>");

    // when
    var blocks = DigestBlocks.of(new DigestMessage.Stories(DAY, digestOf(0, story), List.of()));

    // then
    assertThat(((SectionBlock) blocks.get(2)).getText())
        .isEqualTo(
            PlainTextObject.builder()
                .text("&lt;!channel&gt; *R&amp;D* &lt;@U012AB3CD&gt; &lt;https://e.test|Read&gt;")
                .emoji(false)
                .build());
  }

  @Test
  void shouldLetNoAddressEndItsLinkOrChangeItsText() {
    // given
    var story = storyLinking("A", "https://a.test/x|Click>here<!channel>");

    // when
    var texts =
        texts(DigestBlocks.of(new DigestMessage.Stories(DAY, digestOf(0, story), List.of())));

    // then
    assertThat(texts).last().isEqualTo("<https://a.test/x%7CClick%3Ehere%3C!channel%3E|tollgate>");
  }

  @ParameterizedTest
  @ValueSource(strings = {"javascript:alert(1)", "slack://channel?id=C1", "mailto:a@b.test"})
  void shouldOnlyNameTheFeedOfAnyOtherAddress(String address) {
    // when
    var texts =
        texts(
            DigestBlocks.of(
                new DigestMessage.Stories(
                    DAY, digestOf(0, storyLinking("A", address)), List.of())));

    // then
    assertThat(texts).last().isEqualTo("tollgate");
  }

  @Test
  void shouldFitTenStoriesAtTheBoundsInOneMessage() {
    // given
    var links = nCopies(200, "https://a.test/" + "p".repeat(85)).toArray(String[]::new);
    var stories = nCopies(10, storyLinking("&".repeat(5000), links)).toArray(Story[]::new);

    // when
    var texts =
        texts(
            DigestBlocks.of(
                new DigestMessage.Stories(
                    DAY, digestOf(7, stories), nCopies(500, "a feed & more"))));

    // then
    assertThat(texts).hasSizeLessThanOrEqualTo(50).allMatch(text -> text.length() <= 3000);
    assertThat(texts).filteredOn(text -> text.endsWith("&amp;…")).hasSize(10);
    assertThat(texts).filteredOn(text -> text.matches("(?s).* and \\d+ more")).hasSize(10);
  }

  @ParameterizedTest
  @CsvSource({"3000, false", "3001, true"})
  void shouldCutOnlyASummaryOverTheLimit(int length, boolean cut) {
    // when
    var summary =
        texts(
                DigestBlocks.of(
                    new DigestMessage.Stories(
                        DAY, digestOf(0, storyLinking("a".repeat(length))), List.of())))
            .get(2);

    // then
    assertThat(summary).hasSize(3000);
    assertThat(summary.endsWith("…")).isEqualTo(cut);
  }

  @Test
  void shouldNotCutAnEmojiInHalf() {
    // when
    var summary =
        texts(
                DigestBlocks.of(
                    new DigestMessage.Stories(
                        DAY, digestOf(0, storyLinking("🏦".repeat(2000))), List.of())))
            .get(2);

    // then
    assertThat(summary).isEqualTo("🏦".repeat(1499) + "…");
  }

  @Test
  void shouldNameTheFeedOfAnAddressTooLongForASection() {
    // when
    var texts =
        texts(
            DigestBlocks.of(
                new DigestMessage.Stories(
                    DAY,
                    digestOf(0, storyLinking("A", "https://a.test/" + "p".repeat(3000))),
                    List.of())));

    // then
    assertThat(texts).last().isEqualTo("tollgate");
  }

  @Test
  void shouldNameTheFeedsWithAGapLast() {
    // given
    var message = new DigestMessage.Stories(DAY, digestOf(1), List.of("tollgate", "a<b"));

    // when
    var texts = texts(DigestBlocks.of(message));

    // then
    assertThat(texts)
        .containsExactly(
            "Stablecoin news of 10 February 2026",
            "1 more story did not fit.",
            "Some news of this day may be missing. Feeds with a gap: tollgate, a&lt;b");
  }

  @Test
  void shouldSayInOneLineThatADayHadNoNews() {
    // given
    var message = new DigestMessage.NoNews(DAY, List.of("tollgate"));

    // when
    var texts = texts(DigestBlocks.of(message));

    // then
    assertThat(texts)
        .containsExactly(
            "No stablecoin news on 10 February 2026. Some news of this day may be missing. Feeds"
                + " with a gap: tollgate");
  }

  @Test
  void shouldSayInOneLineThatADayHasTooManyGaps() {
    // given
    var message = new DigestMessage.TooManyGaps(DAY, List.of("tollgate", "a<b"));

    // when
    var texts = texts(DigestBlocks.of(message));

    // then
    assertThat(texts)
        .containsExactly(
            "No digest of 10 February 2026: too much of its news is missing. Feeds with a gap:"
                + " tollgate, a&lt;b");
  }

  @Test
  void shouldSayInOneLineThatADayWasGivenUp() {
    // given
    var message = new DigestMessage.GivenUp(DAY);

    // when
    var texts = texts(DigestBlocks.of(message));

    // then
    assertThat(texts)
        .containsExactly(
            "No digest of 10 February 2026: the news desk gave up after several attempts. Type"
                + " /digest 2026-02-10 to ask for it.");
  }
}
