package com.agentlab.newsdesk.infrastructure.client.slack;

import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.platform.slack.SlackEscaping;

import com.slack.api.model.block.HeaderBlock;
import com.slack.api.model.block.LayoutBlock;
import com.slack.api.model.block.SectionBlock;
import com.slack.api.model.block.composition.MarkdownTextObject;
import com.slack.api.model.block.composition.PlainTextObject;
import com.slack.api.model.block.composition.TextObject;
import lombok.NoArgsConstructor;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
final class DigestBlocks {

  static final int MAX_SECTION_CHARS = 3000;
  static final int MAX_LINK_SECTIONS = 2;

  private static final int MAX_NAME_CHARS = 100;
  private static final int ROOM_FOR_THE_REST = 30;
  private static final int ROOM_FOR_GAPS = 200;
  private static final String GAPS = "Some news of this day may be missing. ";
  private static final String BETWEEN = " · ";
  private static final String CUT = "…";
  private static final Pattern WEB_ADDRESS =
      Pattern.compile("https?://.*", Pattern.CASE_INSENSITIVE);
  private static final DateTimeFormatter DAY =
      DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH);

  static String title(DigestMessage message) {
    var day = DAY.format(message.newsDay());
    return switch (message) {
      case DigestMessage.Stories _ -> "Stablecoin news of " + day;
      case DigestMessage.NoNews _ -> "No stablecoin news on " + day + ".";
      case DigestMessage.TooManyGaps _ ->
          "No digest of " + day + ": too much of its news is missing.";
      case DigestMessage.GivenUp _ ->
          "No digest of "
              + day
              + ": the news desk gave up after several attempts. Type /digest "
              + message.newsDay()
              + " to ask for it.";
    };
  }

  static List<LayoutBlock> of(DigestMessage message) {
    return switch (message) {
      case DigestMessage.Stories stories -> blocksOf(stories);
      case DigestMessage.NoNews noNews -> List.of(section(plain(lineOf(noNews))));
      case DigestMessage.TooManyGaps tooMany ->
          List.of(section(plain(title(tooMany) + " " + feedsOf(tooMany))));
      case DigestMessage.GivenUp givenUp -> List.of(section(plain(title(givenUp))));
    };
  }

  private static List<LayoutBlock> blocksOf(DigestMessage.Stories message) {
    var blocks = new ArrayList<LayoutBlock>();
    blocks.add(HeaderBlock.builder().text(plain(title(message))).build());
    message.digest().stories().forEach(story -> blocks.addAll(blocksOf(story)));
    if (message.digest().storiesNotShown() > 0) {
      blocks.add(section(markdown(notShown(message.digest()))));
    }
    if (!message.feedsWithGap().isEmpty()) {
      blocks.add(section(plain(gapsOf(message))));
    }
    return List.copyOf(blocks);
  }

  private static String lineOf(DigestMessage.NoNews message) {
    var line = title(message);
    return message.feedsWithGap().isEmpty() ? line : line + " " + gapsOf(message);
  }

  private static String gapsOf(DigestMessage message) {
    return GAPS + feedsOf(message);
  }

  private static String feedsOf(DigestMessage message) {
    return "Feeds with a gap: "
        + cut(String.join(", ", message.feedsWithGap()), MAX_SECTION_CHARS - ROOM_FOR_GAPS);
  }

  private static List<LayoutBlock> blocksOf(Story story) {
    var blocks = new ArrayList<LayoutBlock>();
    blocks.add(section(markdown(kindOf(story))));
    blocks.add(section(plain(cut(story.summary(), MAX_SECTION_CHARS))));
    links(story.citations()).forEach(links -> blocks.add(section(markdown(links))));
    return blocks;
  }

  private static String kindOf(Story story) {
    var topics = story.topics().stream().map(DigestBlocks::words).collect(joining(", "));
    return "*" + words(story.category()) + "*" + BETWEEN + topics;
  }

  private static String words(Enum<?> value) {
    var name = value.name().replace('_', ' ');
    return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
  }

  private static String notShown(Digest digest) {
    var count = digest.storiesNotShown();
    return (digest.storiesNotShownApproximate() ? "About " : "")
        + count
        + (count == 1 ? " more story" : " more stories")
        + " did not fit.";
  }

  private static List<String> links(List<FeedItem> citations) {
    var sections = new ArrayList<String>();
    var section = new StringBuilder();
    for (var index = 0; index < citations.size(); index++) {
      var link = link(citations.get(index));
      if (section.length() + BETWEEN.length() + link.length()
          > MAX_SECTION_CHARS - ROOM_FOR_THE_REST) {
        if (sections.size() + 1 == MAX_LINK_SECTIONS) {
          section.append(" and ").append(citations.size() - index).append(" more");
          break;
        }
        sections.add(section.toString());
        section.setLength(0);
      }
      section.append(section.isEmpty() ? "" : BETWEEN).append(link);
    }
    if (!section.isEmpty()) {
      sections.add(section.toString());
    }
    return sections;
  }

  private static String link(FeedItem item) {
    var name = cut(item.feed(), MAX_NAME_CHARS);
    var address =
        SlackEscaping.escaped(
            item.link().value().replace("|", "%7C").replace("<", "%3C").replace(">", "%3E"));
    var link = "<" + address + "|" + name + ">";
    return WEB_ADDRESS.matcher(address).matches()
            && link.length() + BETWEEN.length() <= MAX_SECTION_CHARS - ROOM_FOR_THE_REST
        ? link
        : name;
  }

  private static String cut(String text, int limit) {
    var escaped = SlackEscaping.escaped(text);
    if (escaped.length() <= limit) {
      return escaped;
    }
    var kept = new StringBuilder();
    for (var character : text.codePoints().mapToObj(Character::toString).toList()) {
      var next = SlackEscaping.escaped(character);
      if (kept.length() + next.length() + CUT.length() > limit) {
        break;
      }
      kept.append(next);
    }
    return kept.append(CUT).toString();
  }

  private static SectionBlock section(TextObject text) {
    return SectionBlock.builder().text(text).expand(true).build();
  }

  private static PlainTextObject plain(String text) {
    return PlainTextObject.builder().text(text).emoji(false).build();
  }

  private static MarkdownTextObject markdown(String text) {
    return MarkdownTextObject.builder().text(text).verbatim(true).build();
  }
}
