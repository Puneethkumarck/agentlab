package com.agentlab.regulation.infrastructure.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import lombok.NoArgsConstructor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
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
    refuseUnknownElements(act, body);
    return body.children().stream()
        .filter(block -> block.nameIs(PARAGRAPH) || block.nameIs(TABLE))
        .map(block -> block.nameIs(TABLE) ? table(act, block) : paragraph(block))
        .filter(block -> !(block instanceof WordBlock.Paragraph(_, var text) && text.isBlank()))
        .toList();
  }

  private static String documentIn(String act, byte[] file) {
    try (var zip = new ZipInputStream(new ByteArrayInputStream(file))) {
      for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
        if (DOCUMENT.equals(entry.getName())) {
          return new String(zip.readAllBytes(), UTF_8);
        }
      }
    } catch (IOException _) {
      throw noWordFile(act);
    }
    throw noWordFile(act);
  }

  private static void refuseUnknownElements(String act, Element parent) {
    for (var element : parent.children()) {
      if (FORM.contains(element.tagName())) {
        continue;
      }
      if (!TEXT.contains(element.tagName())) {
        throw ActMalformedException.notReadWhole(
            act, "it holds the unknown element " + element.tagName());
      }
      refuseUnknownElements(act, element);
    }
  }

  private static WordBlock table(String act, Element table) {
    return new WordBlock.Table(
        table.children().stream()
            .filter(row -> row.nameIs("w:tr"))
            .map(row -> cellsOf(act, row))
            .toList());
  }

  private static List<String> cellsOf(String act, Element row) {
    return row.children().stream()
        .filter(cell -> cell.nameIs("w:tc"))
        .map(cell -> textOfCell(act, cell))
        .toList();
  }

  private static String textOfCell(String act, Element cell) {
    var paragraphs =
        cell.children().stream()
            .filter(block -> !FORM.contains(block.tagName()))
            .map(WordFile::paragraph)
            .toList();
    if (!paragraphs.stream().allMatch(paragraph -> CELL_STYLE.equals(paragraph.style()))) {
      throw ActMalformedException.notReadWhole(act, "a table cell has an unknown style");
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
