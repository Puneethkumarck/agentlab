package com.agentlab.regulation.test.fixtures;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;

import lombok.NoArgsConstructor;
import lombok.SneakyThrows;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.zip.ZipEntry;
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
}
