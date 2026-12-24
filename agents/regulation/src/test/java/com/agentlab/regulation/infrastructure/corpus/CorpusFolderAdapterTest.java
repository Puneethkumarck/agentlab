package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.LocalActFixtures.chime;
import static com.agentlab.regulation.test.fixtures.LocalActFixtures.putChimeInto;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_AMENDMENT;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_ISLANDS;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_NOTICE;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.exceptions.CorpusUnreadableException;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CorpusFolderAdapterTest {

  private static final Path LANTERN = Path.of("src/testFixtures/corpus");

  @TempDir private Path folder;

  private Path local;
  private CorpusFolderAdapter files;

  @BeforeEach
  void copyTheLanternRegulation() throws IOException {
    Files.copy(LANTERN.resolve("manifest.json"), folder.resolve("manifest.json"));
    Files.copy(LANTERN.resolve("lantern.xhtml"), folder.resolve("lantern.xhtml"));
    local = folder.resolve("local");
    files = CorpusFolders.reading(folder, local);
  }

  @Test
  void shouldReadEachActWithItsDetailsAndProvisions() {
    // given
    var expected =
        ActDetails.builder()
            .key("lantern")
            .shortName("Lantern Regulation")
            .title("Regulation on paper lanterns, made up for tests")
            .identifier("TEST-LANTERN")
            .version(LocalDate.parse("2026-01-31"))
            .origin(URI.create("https://example.org/lantern"))
            .licence("Made up for tests")
            .jurisdiction(LANTERN_ISLANDS)
            .notice(LANTERN_NOTICE)
            .missingAmendments(List.of(LANTERN_AMENDMENT))
            .format(ActFormat.CONSOLIDATED_EU_ACT)
            .build();

    // when
    var acts = files.read();

    // then
    assertThat(acts)
        .singleElement()
        .satisfies(act -> {
          assertThat(act.details()).isEqualTo(expected);
          assertThat(act.provisions())
              .extracting(provision -> provision.address().toString())
              .containsExactly(
                  "lantern:1",
                  "lantern:2",
                  "lantern:2(1)",
                  "lantern:2(2)",
                  "lantern:3",
                  "lantern:3(1)",
                  "lantern:3(1)(a)",
                  "lantern:3(1)(b)",
                  "lantern:3(1)(b)(i)",
                  "lantern:3(1)(b)(ii)",
                  "lantern:3(2)",
                  "lantern:4",
                  "lantern:4(1)",
                  "lantern:4(2)");
        });
  }

  @Test
  void shouldKeepItsHashWhileNothingChanges() {
    // when
    var hash = files.hash();

    // then
    assertThat(hash).hasSize(64).isEqualTo(files.hash());
  }

  @Test
  void shouldHashEachParsersVersionWithTheManifest() throws Exception {
    // given
    var hashed =
        "parser CONSOLIDATED_EU_ACT 3\nparser US_PUBLIC_LAW 1\n"
            + "parser JAPANESE_ACT_IN_ENGLISH 2\n"
            + Files.readString(folder.resolve("manifest.json"));
    var expected =
        HexFormat.of()
            .formatHex(MessageDigest.getInstance("SHA-256").digest(hashed.getBytes(UTF_8)));

    // when
    var hash = files.hash();

    // then
    assertThat(hash).isEqualTo(expected);
  }

  @Test
  void shouldChangeItsHashWithTheManifest() throws IOException {
    // given
    var before = files.hash();
    var manifest = folder.resolve("manifest.json");
    Files.writeString(manifest, Files.readString(manifest).replace("2026-01-31", "2026-02-28"));

    // when
    var after = files.hash();

    // then
    assertThat(after).isNotEqualTo(before);
  }

  @Test
  void shouldRefuseAFileThatDiffersFromItsManifest() throws IOException {
    // given
    var act = folder.resolve("lantern.xhtml");
    Files.writeString(act, Files.readString(act).replace("EUR 100", "EUR 900"));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining("lantern.xhtml")
        .hasMessageContaining("SHA-256");
  }

  @Test
  void shouldReadALocalActWhoseFileIsPresent() {
    // given
    putChimeInto(local);

    // when
    var acts = files.read();

    // then
    assertThat(acts)
        .extracting(act -> act.details().key(), act -> act.provisions().isEmpty())
        .containsExactly(tuple("lantern", false), tuple("chime", false));
  }

  @Test
  void shouldNameItsLocalActs() {
    // when
    var acts = files.localActs();

    // then
    assertThat(acts).containsExactly(chime());
  }

  @Test
  void shouldRefuseALinkThatLeadsNowhereInsteadOfALocalFile() throws IOException {
    // given
    Files.createDirectories(local);
    var link = Files.createSymbolicLink(local.resolve("chime.xhtml"), folder.resolve("moved-away"));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining(link.toString());
  }

  @Test
  void shouldChangeItsHashWhenALocalFileIsAddedAndGoBackWhenItIsRemoved() throws IOException {
    // given
    var without = files.hash();
    var file = putChimeInto(local);
    var with = files.hash();
    Files.delete(file);

    // when
    var again = files.hash();

    // then
    assertThat(again).isEqualTo(without).isNotEqualTo(with);
  }

  @Test
  void shouldRefuseALocalFileThatDiffersFromItsManifest() throws IOException {
    // given
    var file = putChimeInto(local);
    Files.writeString(file, "another text");

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining(file.toString())
        .hasMessageContaining("SHA-256");
  }

  @Test
  void shouldRefuseALocalFileItCannotRead() throws IOException {
    // given
    var file = Files.createDirectories(local.resolve("chime.xhtml"));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining(file.toString());
  }

  @Test
  void shouldRefuseAMissingFile() throws IOException {
    // given
    Files.delete(folder.resolve("lantern.xhtml"));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining("lantern.xhtml");
  }

  @ParameterizedTest
  @ValueSource(strings = {"licence", "jurisdiction", "notice", "missingAmendments", "local"})
  void shouldRefuseAManifestThatLeavesOutAField(String field) throws IOException {
    // given
    var manifest = folder.resolve("manifest.json");
    var whole = Files.readString(manifest);
    Files.writeString(manifest, whole.replace("\"" + field + "\"", "\"other\""));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining("manifest.json");
  }

  @ParameterizedTest
  @ValueSource(strings = {LANTERN_ISLANDS, LANTERN_NOTICE, LANTERN_AMENDMENT})
  void shouldRefuseAManifestWithABlankInsteadOf(String words) throws IOException {
    // given
    var manifest = folder.resolve("manifest.json");
    Files.writeString(manifest, Files.readString(manifest).replace(words, " "));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining("manifest.json");
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"other\": \"CONSOLIDATED_EU_ACT\"", "\"format\": \"SCROLL\""})
  void shouldRefuseAManifestWithoutAKnownFormat(String instead) throws IOException {
    // given
    var manifest = folder.resolve("manifest.json");
    Files.writeString(
        manifest,
        Files.readString(manifest).replace("\"format\": \"CONSOLIDATED_EU_ACT\"", instead));

    // when
    var thrown = catchThrowable(files::hash);

    // then
    assertThat(thrown)
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessageContaining("manifest.json");
  }

  @Test
  void shouldHoldTheFourActsInTheDefaultFolder() {
    // given
    var defaults = CorpusFolders.reading(Path.of("corpus"));

    // when
    var acts = defaults.read();

    // then
    assertThat(acts)
        .extracting(
            act -> act.details().identifier(),
            act -> act.details().version(),
            act -> act.details().jurisdiction())
        .containsExactly(
            tuple("02023R1114-20240109", LocalDate.parse("2024-01-09"), "European Union"),
            tuple("02009L0110-20180113", LocalDate.parse("2018-01-13"), "European Union"),
            tuple("Public Law 119-27", LocalDate.parse("2025-07-18"), "United States"),
            tuple("Act No. 59 of 2009", LocalDate.parse("2023-06-01"), "Japan"));
  }

  @Test
  void shouldSayWhatTheTextOfEachDefaultActIsWorth() {
    // given
    var defaults = CorpusFolders.reading(Path.of("corpus"));

    // when
    var notices = defaults.read().stream().map(act -> act.details().notice()).toList();

    // then
    assertThat(notices)
        .satisfiesExactly(
            mica -> assertThat(mica).contains("no legal effect", "Official Journal", "authentic"),
            directive -> assertThat(directive).isEqualTo(notices.getFirst()),
            genius -> assertThat(genius).contains("as enacted", "without later amendments"),
            japan ->
                assertThat(japan)
                    .contains(
                        "reference translation",
                        "Only the Japanese original has legal effect",
                        "Supplementary provisions"));
  }
}
