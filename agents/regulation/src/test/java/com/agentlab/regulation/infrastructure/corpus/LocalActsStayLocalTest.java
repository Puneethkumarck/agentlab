package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.LocalActFixtures.chime;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.test.corpus.Git;
import com.agentlab.regulation.test.corpus.LocalActMentions;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LocalActsStayLocalTest {

  private static final Path CORPUS = Path.of("corpus");
  private static final Path LOCAL = Path.of("corpus-local");
  private static final List<Path> COMMITTED =
      List.of(
          Path.of("evals"),
          Path.of("src/businessTest/resources/recordings"),
          Path.of("../../docs/figures/regulation.py"));

  @TempDir private Path folder;

  @Test
  void shouldKeepTheLocalFolderOutOfGit() {
    // when
    var ignored = Git.ignores(LOCAL.resolve("rulebook.docx"));

    // then
    assertThat(ignored).isTrue();
  }

  @Test
  void shouldHoldNoCommittedFileInTheLocalFolder() {
    // when
    var tracked = Git.tracked(LOCAL);

    // then
    assertThat(tracked).isEmpty();
  }

  @Test
  void shouldCommitTheFilesOfCommittedActsAndNoOther() throws IOException {
    // given
    var manifest =
        JsonMapper.shared()
            .readValue(Files.readString(CORPUS.resolve("manifest.json")), Manifest.class);
    var expected =
        Stream.concat(
                Stream.of("manifest.json"),
                manifest.acts().stream().filter(entry -> !entry.local()).map(Manifest.Entry::file))
            .map(file -> CORPUS.resolve(file).toString())
            .toList();

    // when
    var tracked = Git.tracked(CORPUS);

    // then
    assertThat(tracked).containsExactlyInAnyOrderElementsOf(expected);
  }

  @Test
  void shouldKeepTheLocalFolderOutOfTheImageBuild() throws IOException {
    // when
    var ignored = Files.readAllLines(Path.of("../../.dockerignore"));

    // then
    assertThat(ignored).contains("**/corpus-local/");
  }

  @Test
  void shouldFindNoProvisionOfALocalActInACommittedFile() {
    // given
    var mentions = new LocalActMentions(CorpusFolders.reading(CORPUS).localActs());

    // when
    var found = COMMITTED.stream().flatMap(path -> mentions.under(path).stream()).toList();

    // then
    assertThat(found).isEmpty();
  }

  @Test
  void shouldFindNoProvisionOfALocalActInAPictureDescriptionOfTheReadme() {
    // given
    var mentions = new LocalActMentions(CorpusFolders.reading(CORPUS).localActs());

    // when
    var found = mentions.inPictureDescriptions(Path.of("README.md"));

    // then
    assertThat(found).isEmpty();
  }

  @Test
  void shouldFindAProvisionOfALocalActInAPictureDescription() throws IOException {
    // given
    var readme = folder.resolve("README.md");
    Files.writeString(
        readme,
        "chime:1 in the text is documentation. ![Steps that lead to chime:2(1)](steps.svg)");

    // when
    var found = new LocalActMentions(List.of(chime())).inPictureDescriptions(readme);

    // then
    assertThat(found).containsExactly("%s: chime:2(1)".formatted(readme));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "doc:data:Chime Charter Art. 3(1)|Chime Charter Art. 3(1)",
        "doc:data:chime:3(1)|chime:3(1)",
        "It says:\\nchime:3(1)|chime:3(1)",
        "It says:\\nChime Charter Art. 3|Chime Charter Art. 3",
        "Chime\u00a0Charter Art.\u00a03|Chime\u00a0Charter Art.\u00a03"
      })
  void shouldFindAProvisionBehindALabelALineBreakOrAFixedSpace(String text, String provision)
      throws IOException {
    // given
    var file = folder.resolve("recording.json");
    Files.writeString(file, text);

    // when
    var found = new LocalActMentions(List.of(chime())).under(folder);

    // then
    assertThat(found).containsExactly("%s: %s".formatted(file, provision));
  }

  @ParameterizedTest
  @ValueSource(strings = {"chime:3(1)(a)", "chime:II", "Chime Charter Art. 3(1)"})
  void shouldFindAProvisionOfALocalActInAReport(String provision) throws IOException {
    // given
    var report = folder.resolve("report.md");
    Files.writeString(report, "| ring | no | %s | 3 |".formatted(provision));

    // when
    var found = new LocalActMentions(List.of(chime())).under(folder);

    // then
    assertThat(found).containsExactly("%s: %s".formatted(report, provision));
  }

  @ParameterizedTest
  @ValueSource(strings = {"psa:3(1)", "windchime:3", "The Chime Charter is not held.", "chime: 3"})
  void shouldAllowWordsThatNameNoProvisionOfALocalAct(String words) throws IOException {
    // given
    Files.writeString(folder.resolve("report.md"), words);

    // when
    var found = new LocalActMentions(List.of(chime())).under(folder);

    // then
    assertThat(found).isEmpty();
  }
}
