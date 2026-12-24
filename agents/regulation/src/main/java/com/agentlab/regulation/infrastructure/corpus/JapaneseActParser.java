package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActStructure;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;
import com.agentlab.regulation.infrastructure.corpus.WordBlock.Paragraph;
import com.agentlab.regulation.infrastructure.corpus.WordBlock.Table;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

@RequiredArgsConstructor
class JapaneseActParser {

  private static final String CHAPTER = "en3";
  private static final String SECTION = "enf2";
  private static final String CAPTION = "ena";
  private static final String ARTICLE = "enf3";
  private static final Pattern CHAPTER_LINE =
      Pattern.compile("Chapter (?<roman>[IVXLC]+)(?<inserted>(?:-\\d{1,4})*) (?<heading>.+)");
  private static final Pattern SECTION_LINE = Pattern.compile("Section (\\d+) (?<heading>.+)");
  private static final Pattern CAPTION_LINE = Pattern.compile("\\((?<caption>.+)\\)");
  private static final Pattern ARTICLE_LINE =
      Pattern.compile("Article (?<number>\\d{1,4}(?:-\\d{1,4})*)  (?<text>\\S.*)");
  private static final Pattern NUMBERED = Pattern.compile("\\(\\d+\\) .*");
  private static final int MOST_CHAPTERS = 99;

  private final ActDetails details;
  private final List<ProvisionDraft> articles = new ArrayList<>();
  private final List<OpenDivision> divisions = new ArrayList<>();
  private final List<OpenLevel> open = new ArrayList<>();
  private InsertedNumber chapter = InsertedNumber.NONE;
  private InsertedNumber article = InsertedNumber.NONE;
  private int sections;
  private String caption = "";

  Act parse(List<WordBlock> blocks) {
    var start =
        IntStream.range(0, blocks.size())
            .filter(index -> hasStyle(blocks.get(index), CHAPTER))
            .findFirst()
            .orElseThrow(() -> withoutChapter(blocks));
    if (blocks.subList(0, start).stream().anyMatch(block -> hasStyle(block, ARTICLE))) {
      throw refused("an article stands before the first chapter");
    }
    blocks.subList(start, blocks.size()).forEach(this::add);
    refuseOpenCaption();
    if (articles.isEmpty()) {
      throw ActMalformedException.noArticle(details.key());
    }
    return new Act(
        details,
        ProvisionDraft.allProvisions(articles),
        new ActStructure(
            divisions.stream().map(OpenDivision::division).toList(), List.of(), List.of()));
  }

  private ActMalformedException withoutChapter(List<WordBlock> blocks) {
    return blocks.stream().anyMatch(block -> hasStyle(block, ARTICLE))
        ? refused("it has no chapter")
        : ActMalformedException.noArticle(details.key());
  }

  private void add(WordBlock block) {
    switch (block) {
      case Table table when open.isEmpty() -> throw refused("a table stands outside an article");
      case Table table -> addTable(table);
      case Paragraph(var style, var text) when CHAPTER.equals(style) -> addChapter(text);
      case Paragraph(var style, var text) when SECTION.equals(style) -> addSection(text);
      case Paragraph(var style, var text) when CAPTION.equals(style) -> addCaption(text);
      case Paragraph(var style, var text) when ARTICLE.equals(style) -> addArticle(text);
      case Paragraph(var style, var text) ->
          addBelowArticle(
              JapaneseLevel.ofStyle(style)
                  .orElseThrow(
                      () -> refused("\"%s\" has the unknown style %s".formatted(text, style))),
              text);
    }
  }

  private void addTable(Table table) {
    refuseOpenCaption();
    open.getLast().draft.lines(table.lines());
  }

  private void addChapter(String line) {
    refuseOpenCaption();
    var read = matched(CHAPTER_LINE, line);
    var number = InsertedNumber.of(arabic(read.group("roman"), line) + read.group("inserted"));
    if (!number.follows(chapter)) {
      throw notFollowing(line);
    }
    chapter = number;
    sections = 0;
    open.clear();
    divisions.add(
        new OpenDivision(
            details.key(),
            "Chapter " + read.group("roman") + read.group("inserted"),
            read.group("heading"),
            true));
  }

  private void addSection(String line) {
    refuseOpenCaption();
    var read = matched(SECTION_LINE, line);
    sections++;
    if (!read.group(1).equals(String.valueOf(sections))) {
      throw notFollowing(line);
    }
    open.clear();
    divisions.add(
        new OpenDivision(
            details.key(),
            "%s, Section %d".formatted(currentChapter().name, sections),
            read.group("heading"),
            false));
  }

  private void addCaption(String line) {
    refuseOpenCaption();
    caption = matched(CAPTION_LINE, line).group("caption");
  }

  private void addArticle(String line) {
    var read = matched(ARTICLE_LINE, line);
    var number = InsertedNumber.of(read.group("number"));
    if (!number.follows(article)) {
      throw notFollowing(line);
    }
    article = number;
    var label = read.group("number");
    var title = caption.isEmpty() ? divisions.getLast().heading : caption;
    caption = "";
    var address = ProvisionAddress.ofArticle(details.key(), label);
    var draft = new ProvisionDraft(address, ProvisionKind.ARTICLE, title);
    articles.add(draft);
    currentChapter().articles.add(label);
    if (!divisions.getLast().isChapter) {
      divisions.getLast().articles.add(label);
    }
    open.clear();
    open.add(new OpenLevel(address, draft));
    addFirstParagraph(read.group("text"));
  }

  private void addFirstParagraph(String text) {
    if (NUMBERED.matcher(text).matches()) {
      addBelowArticle(JapaneseLevel.PARAGRAPH, text);
    } else {
      open(JapaneseLevel.PARAGRAPH, "", text);
      open.getFirst().isUnnumbered = true;
    }
  }

  private void addBelowArticle(JapaneseLevel level, String line) {
    refuseOpenCaption();
    if (open.size() < level.above()) {
      throw notFollowing(line);
    }
    var parent = open.get(level.above() - 1);
    var number = "(%s)".formatted(level.labelAt(parent.children + 1));
    if (parent.isUnnumbered || !line.startsWith(number + " ")) {
      throw notFollowing(line);
    }
    open(level, number, line.substring(number.length() + 1));
  }

  private void open(JapaneseLevel level, String number, String text) {
    open.subList(level.above(), open.size()).clear();
    var parent = open.getLast();
    parent.children++;
    var label = level.labelAt(parent.children);
    var draft = parent.draft.child(label, number, level.kind);
    draft.lines(List.of(text));
    open.add(new OpenLevel(parent.address.child(label), draft));
  }

  private OpenDivision currentChapter() {
    return divisions.reversed().stream()
        .filter(division -> division.isChapter)
        .findFirst()
        .orElseThrow();
  }

  private int arabic(String roman, String line) {
    return IntStream.rangeClosed(1, MOST_CHAPTERS)
        .filter(number -> JapaneseLevel.roman(number).equalsIgnoreCase(roman))
        .findFirst()
        .orElseThrow(() -> notFollowing(line));
  }

  private Matcher matched(Pattern pattern, String line) {
    var matcher = pattern.matcher(line);
    if (!matcher.matches()) {
      throw notFollowing(line);
    }
    return matcher;
  }

  private void refuseOpenCaption() {
    if (!caption.isEmpty()) {
      throw refused("the caption (%s) has no article".formatted(caption));
    }
  }

  private ActMalformedException notFollowing(String line) {
    return refused("\"%s\" does not follow what stands before it".formatted(line));
  }

  private ActMalformedException refused(String reason) {
    var place = open.isEmpty() ? details.key() : open.getLast().address.toString();
    return ActMalformedException.notReadWhole(place, reason);
  }

  private static boolean hasStyle(WordBlock block, String style) {
    return block instanceof Paragraph(var its, _) && its.equals(style);
  }

  @RequiredArgsConstructor
  private static final class OpenLevel {
    private final ProvisionAddress address;
    private final ProvisionDraft draft;
    private int children;
    private boolean isUnnumbered;
  }

  @RequiredArgsConstructor
  private static final class OpenDivision {
    private final String act;
    private final String name;
    private final String heading;
    private final boolean isChapter;
    private final List<String> articles = new ArrayList<>();

    private Division division() {
      return new Division(act, name, heading, articles);
    }
  }
}
