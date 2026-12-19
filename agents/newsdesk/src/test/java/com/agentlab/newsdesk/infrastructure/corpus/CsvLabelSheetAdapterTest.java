package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.DATE;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayTitled;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayWithTitleAndTeaser;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheet;
import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.exceptions.LabelSheetUnreadableException;
import com.agentlab.newsdesk.domain.label.LabelPass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CsvLabelSheetAdapterTest {

  @TempDir private Path corpus;
  private CsvLabelSheetAdapter sheets;
  private Path file;

  @BeforeEach
  void setUp() throws IOException {
    sheets = new CsvLabelSheetAdapter(new CorpusProperties(corpus, 500));
    file = Files.createDirectories(corpus.resolve("labels")).resolve("2026-02-10.csv");
  }

  @Test
  void shouldKeepAwkwardTitlesInTheirOwnCellAsText() throws IOException {
    // given
    var day = dayTitled("One, two", "A \"quoted\" word", "Two\nlines", "=SUM(A1:A9)", "Café €5");

    // when
    var written = sheets.writeBlank(day, LabelPass.FIRST);

    // then
    assertThat(written).isEqualTo(file);
    assertThat(Files.readString(file))
        .isEqualTo(
            """
            \uFEFF"number","feed","title","teaser","link","in scope","category"
            "1","ledger","One, two","A teaser.","https://ledger.example/1","",""
            "2","ledger","A ""quoted"" word","A teaser.","https://ledger.example/2","",""
            "3","ledger","Two
            lines","A teaser.","https://ledger.example/3","",""
            "4","ledger","'=SUM(A1:A9)","A teaser.","https://ledger.example/4","",""
            "5","ledger","Café €5","A teaser.","https://ledger.example/5","",""
            """);
    assertThat(sheets.find(DATE, LabelPass.FIRST)).contains(sheet("", "", "", "", ""));
  }

  @ParameterizedTest
  @ValueSource(strings = {"=1+1", "+3% in a day", "-5% in a day", "@mint", " =1+1"})
  void shouldWriteATitleOrTeaserThatStartsLikeAFormulaAsText(String text) throws IOException {
    // when
    sheets.writeBlank(dayWithTitleAndTeaser(text), LabelPass.FIRST);

    // then
    assertThat(Files.readString(file))
        .endsWith(
            "\"1\",\"ledger\",\"'%s\",\"'%s\",\"https://ledger.example/1\",\"\",\"\"\n"
                .formatted(text, text));
  }

  @Test
  void shouldReadASemicolonSheetWithCommasInItsOwnersColumn() throws IOException {
    // given
    Files.writeString(
        file,
        """
        number;link;in scope;category;notes, why;"a, b, c, d, e, f"
        1;https://ledger.example/1;n;;no, not ours;
        """);

    // when
    var sheet = sheets.find(DATE, LabelPass.FIRST);

    // then
    assertThat(sheet).contains(sheet("n"));
  }

  @Test
  void shouldSayOnWhichLineASheetIsBroken() throws IOException {
    // given
    Files.writeString(
        file, "title,link,in scope,category\n\"Open quote,https://ledger.example/1,n,\n");

    // when/then
    assertThatThrownBy(() -> sheets.find(DATE, LabelPass.FIRST))
        .isInstanceOf(LabelSheetUnreadableException.class)
        .hasMessageStartingWith("Could not read or write the label sheet %s: line ".formatted(file))
        .hasMessageContaining("Missing closing quote");
  }

  @Test
  void shouldKeepTheSecondSheetUnderItsOwnName() {
    // when
    var written = sheets.writeBlank(dayTitled("One"), LabelPass.SECOND);

    // then
    assertThat(written).isEqualTo(corpus.resolve("labels/2026-02-10.second.csv"));
    assertThat(sheets.find(DATE, LabelPass.FIRST)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {",", ";", "\t"})
  void shouldReadWhatASpreadsheetSaved(String delimiter) throws IOException {
    // given
    Files.writeString(
        file,
        """
        \uFEFFnumber|Title|Link|In scope|Category|my notes|\r
        1|"a | b\nc"|https://ledger.example/1|y|market|sure|\r
        2|plain|https://ledger.example/2|n\r
        ||||||\r
        """
            .replace("|", delimiter));

    // when
    var sheet = sheets.find(DATE, LabelPass.FIRST);

    // then
    assertThat(sheet).contains(sheet("y market", "n"));
  }

  @Test
  void shouldReadLabelsOfASheetThatIsNotUtf8() throws IOException {
    // given
    Files.write(
        file,
        "title,link,in scope,category\nCaf\u00e9,https://ledger.example/1,n,\n"
            .getBytes(ISO_8859_1));

    // when
    var sheet = sheets.find(DATE, LabelPass.FIRST);

    // then
    assertThat(sheet).contains(sheet("n"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "number,link,category\n1,https://ledger.example/1,\n"})
  void shouldRefuseASheetWithoutItsColumns(String text) throws IOException {
    // given
    Files.writeString(file, text);

    // when/then
    assertThatThrownBy(() -> sheets.find(DATE, LabelPass.FIRST))
        .isInstanceOf(LabelSheetUnreadableException.class)
        .hasMessage(
            "The label sheet %s needs the columns [category, in scope, link]".formatted(file));
  }
}
