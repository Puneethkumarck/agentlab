package com.agentlab.regulation.infrastructure.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import lombok.NoArgsConstructor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipInputStream;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;

@NoArgsConstructor(access = PRIVATE)
final class WordFile {

  private static final String DOCUMENT = "word/document.xml";
  private static final String PARAGRAPH = "w:p";
  private static final String TABLE = "w:tbl";
  private static final String BREAK = "w:br";
  private static final String CELL_STYLE = "jaen";
  private static final Set<String> TEXT =
      Set.of(PARAGRAPH, "w:r", "w:t", BREAK, "w:lastRenderedPageBreak", TABLE, "w:tr", "w:tc");
  private static final Set<String> FORM =
      Set.of("w:pPr", "w:rPr", "w:tblPr", "w:tblGrid", "w:tblPrEx", "w:trPr", "w:tcPr", "w:sectPr");

  static List<WordBlock> blocksOf(String act, byte[] file) {
    var body = Jsoup.parse(documentIn(act, file), "", Parser.xmlParser()).selectFirst("w|body");
    if (body == null) {
      throw noWordFile(act);
    }
    var blocks = new ArrayList<WordBlock>();
    for (var element : body.children()) {
      var place = "block " + (element.elementSiblingIndex() + 1);
      refuseUnknownElements(act, place, List.of(element));
      if (element.nameIs(TABLE)) {
        blocks.add(table(act, place, element));
      } else if (element.nameIs(PARAGRAPH) && !paragraph(element).text().isBlank()) {
        blocks.add(paragraph(element));
      }
    }
    return List.copyOf(blocks);
  }

  private static String documentIn(String act, byte[] file) {
    try (var zip = new ZipInputStream(new ByteArrayInputStream(file))) {
      for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
        if (DOCUMENT.equals(entry.getName())) {
          return new String(zip.readAllBytes(), UTF_8);
        }
      }
    } catch (IOException broken) {
      throw ActMalformedException.noWordFile(act, broken);
    }
    throw noWordFile(act);
  }

  private static void refuseUnknownElements(String act, String place, List<Element> elements) {
    for (var element : elements) {
      if (FORM.contains(element.tagName())) {
        continue;
      }
      if (!TEXT.contains(element.tagName())) {
        throw ActMalformedException.notReadWhole(
            act, "%s holds the unknown element %s".formatted(place, element.tagName()));
      }
      refuseUnknownElements(act, place, element.children());
    }
  }

  private static WordBlock table(String act, String place, Element table) {
    var rows = new ArrayList<List<String>>();
    for (var row : table.select("> w|tr")) {
      var cells = new ArrayList<String>();
      for (var cell : row.select("> w|tc")) {
        cells.add(
            goesOnFromAbove(cell)
                ? rows.getLast().get(cells.size())
                : textOfCell(act, place, cell));
      }
      rows.add(cells);
    }
    return new WordBlock.Table(rows);
  }

  private static boolean goesOnFromAbove(Element cell) {
    var merge = cell.selectFirst("> w|tcPr > w|vMerge");
    return merge != null && !"restart".equals(merge.attr("w:val"));
  }

  private static String textOfCell(String act, String place, Element cell) {
    var paragraphs =
        cell.children().stream()
            .filter(block -> !FORM.contains(block.tagName()))
            .map(WordFile::paragraph)
            .toList();
    if (!paragraphs.stream().allMatch(paragraph -> CELL_STYLE.equals(paragraph.style()))) {
      throw ActMalformedException.notReadWhole(
          act, "a table cell in %s has an unknown style".formatted(place));
    }
    return paragraphs.stream()
        .map(WordBlock.Paragraph::text)
        .collect(joining(" "))
        .replaceAll("\\s+", " ")
        .strip();
  }

  private static WordBlock.Paragraph paragraph(Element paragraph) {
    var style = paragraph.selectFirst("> w|pPr > w|pStyle");
    var text =
        paragraph.select("w|t, w|br").stream()
            .map(part -> part.nameIs(BREAK) ? " " : part.wholeText())
            .collect(joining());
    return new WordBlock.Paragraph(style == null ? "none" : style.attr("w:val"), text);
  }

  private static ActMalformedException noWordFile(String act) {
    return ActMalformedException.notReadWhole(act, "it is no Word file");
  }
}
