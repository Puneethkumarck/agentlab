package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
class EuDivisionParser {

  private static final String DIVISIONS = "div[id^=tis_]";
  private static final String ARTICLE_NUMBERS = "div.eli-subdivision[id^=art_] .title-article-norm";
  private static final Pattern TITLE = Pattern.compile("TITLE ([IVX]+)");
  private static final Pattern CHAPTER = Pattern.compile("CHAPTER (\\d+)");

  List<Division> parse(String act, String xhtml) {
    return Jsoup.parse(xhtml).select(DIVISIONS).stream()
        .map(division ->
            new Division(act, nameOf(act, division), line(division, 2), articlesIn(division)))
        .toList();
  }

  private static String nameOf(String act, Element division) {
    var number = line(division, 1);
    var title = TITLE.matcher(number);
    if (title.matches()) {
      return "Title " + title.group(1);
    }
    var chapter = CHAPTER.matcher(number);
    var above = division.parent();
    if (chapter.matches() && above != null && above.is(DIVISIONS)) {
      return "%s, Chapter %s".formatted(nameOf(act, above), chapter.group(1));
    }
    throw ActMalformedException.divisionWithoutName(act, division.id());
  }

  private static String line(Element division, int level) {
    var line = division.selectFirst("> .title-division-" + level);
    return line == null ? "" : ActText.of(line);
  }

  private static List<String> articlesIn(Element division) {
    return division.select(ARTICLE_NUMBERS).stream()
        .map(number -> ActText.of(number).replace("Article ", ""))
        .toList();
  }
}
