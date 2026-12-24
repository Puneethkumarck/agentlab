package com.agentlab.regulation.test.fixtures;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;

import lombok.NoArgsConstructor;
import lombok.SneakyThrows;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

@NoArgsConstructor(access = PRIVATE)
public final class JapaneseActFixtures {

  public static ActDetails details() {
    return ActFixtures.details("beacon").toBuilder()
        .shortName("Beacon Act")
        .format(ActFormat.JAPANESE_ACT_IN_ENGLISH)
        .build();
  }

  public static byte[] act(String... body) {
    return wordFile(
        styled("en", "Beacon Act")
            + styled("en5", "Chapter I General Provisions (Article 1)")
            + styled("enc", "Supplementary Provisions")
            + styled("en3", "Chapter I General Provisions")
            + String.join("", body));
  }

  public static byte[] harbour(Map<String, String> texts) {
    UnaryOperator<String> at = place -> texts.getOrDefault(place, "Keep it lit.");
    return act(
        article("1  " + at.apply("1(1)")),
        item("(i) " + at.apply("1(1)(i)")),
        item("(ii) " + at.apply("1(1)(ii)")),
        article("2  (1) " + at.apply("2(1)")),
        paragraph("(2) " + at.apply("2(2)")),
        item("(i) " + at.apply("2(2)(i)")),
        item("(ii) " + at.apply("2(2)(ii)")),
        item("(iii) " + at.apply("2(2)(iii)")),
        item("(iv) " + at.apply("2(2)(iv)")),
        subItem("(a) " + at.apply("2(2)(iv)(a)")),
        subItem("(b) " + at.apply("2(2)(iv)(b)")),
        paragraph("(3) " + at.apply("2(3)")),
        article("2-2  (1) " + at.apply("2-2(1)")),
        paragraph("(2) " + at.apply("2-2(2)")),
        styled("en3", "Chapter II Harbours"),
        styled("enf2", "Section 1 Piers"),
        article("3  " + at.apply("3(1)")),
        styled("enf2", "Section 2 Buoys"),
        article("4  (1) " + at.apply("4(1)")),
        paragraph("(2) " + at.apply("4(2)")),
        article("5  " + at.apply("5(1)")));
  }

  public static byte[] wordFile(String body) {
    return zipped(
        "word/document.xml",
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">\
        <w:body>%s<w:sectPr/></w:body></w:document>
        """
            .formatted(body));
  }

  @SneakyThrows
  public static byte[] zipped(String name, String content) {
    var bytes = new ByteArrayOutputStream();
    try (var zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
      zip.putNextEntry(new ZipEntry(name));
      zip.write(content.getBytes(UTF_8));
    }
    return bytes.toByteArray();
  }

  public static String caption(String text) {
    return styled("ena", "(" + text + ")");
  }

  public static String article(String text) {
    return styled("enf3", "Article " + text);
  }

  public static String paragraph(String text) {
    return styled("enf4", text);
  }

  public static String item(String text) {
    return styled("enf6", text);
  }

  public static String subItem(String text) {
    return styled("enf9", text);
  }

  public static String styled(String style, String text) {
    return "<w:p><w:pPr><w:pStyle w:val=\"%s\"/></w:pPr>%s</w:p>".formatted(style, run(text));
  }

  public static String run(String text) {
    return "<w:r><w:t xml:space=\"preserve\">%s</w:t></w:r>".formatted(text);
  }

  public static String table(String... rows) {
    return "<w:tbl><w:tblPr/><w:tblGrid/>%s</w:tbl>".formatted(String.join("", rows));
  }

  public static String row(String... cells) {
    return Arrays.stream(cells)
        .map(cell -> "<w:tc><w:tcPr/>%s</w:tc>".formatted(styled("jaen", cell)))
        .collect(joining("", "<w:tr>", "</w:tr>"));
  }

  @SneakyThrows
  public static List<RawParagraph> rawParagraphs(Path file) {
    try (var zip = new ZipFile(file.toFile())) {
      var entry = zip.getEntry("word/document.xml");
      var xml = new String(zip.getInputStream(entry).readAllBytes(), UTF_8);
      return Pattern.compile("<w:p[ >].*?</w:p>", Pattern.DOTALL)
          .matcher(xml)
          .results()
          .map(match -> RawParagraph.of(match.group()))
          .toList();
    }
  }

  @SneakyThrows
  public static void writeCorpus(Path folder, byte[] act) {
    Files.write(folder.resolve("beacon.docx"), act);
    var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(act));
    Files.writeString(
        folder.resolve("manifest.json"),
        """
        {"acts": [{"key": "beacon", "shortName": "Beacon Act", "title": "Act on beacons, made up",
          "identifier": "TEST-BEACON", "version": "2026-01-31", "origin": "https://example.org/beacon",
          "licence": "Made up for tests", "jurisdiction": "Beacon Bay",
          "notice": "This is a reference translation.",
          "missingAmendments": ["Act No. 9 of 2026"], "local": false,
          "format": "JAPANESE_ACT_IN_ENGLISH", "file": "beacon.docx", "sha256": "%s"}]}
        """
            .formatted(digest));
  }

  public record RawParagraph(String style, String text) {

    private static final Pattern STYLE = Pattern.compile("<w:pStyle w:val=\"([^\"]+)\"");
    private static final Pattern TEXT = Pattern.compile("<w:t(?: [^>]*)?>([^<]*)</w:t>");

    private static RawParagraph of(String xml) {
      var style = STYLE.matcher(xml);
      var text = TEXT.matcher(xml).results().map(match -> match.group(1)).collect(joining());
      return new RawParagraph(
          style.find() ? style.group(1) : "",
          text.replace("&lt;", "<")
              .replace("&gt;", ">")
              .replace("&quot;", "\"")
              .replace("&amp;", "&"));
    }
  }
}
