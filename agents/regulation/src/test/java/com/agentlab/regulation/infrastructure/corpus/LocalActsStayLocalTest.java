package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.LocalActFixtures.chime;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.test.corpus.Git;
import com.agentlab.regulation.test.corpus.LocalActMentions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LocalActsStayLocalTest {

  private static final Path LOCAL = Path.of("corpus-local");
  private static final List<Path> COMMITTED =
      List.of(
          Path.of("evals"),
          Path.of("src/businessTest/resources/recordings"),
          Path.of("docs/images"),
          Path.of("../../docs/figures/regulation.py"));

  @TempDir private Path folder;

  @Test
  void shouldKeepTheLocalFolderOutOfGit() {
    // when
    var ignored = Git.ignores(LOCAL.resolve("rulebook.docx"));

    // then
    assertThat(ignored).isTrue();
    assertThat(Git.tracked(LOCAL)).isEmpty();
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
    var mentions = new LocalActMentions(CorpusFolders.reading(Path.of("corpus")).localActs());

    // when
    var found = COMMITTED.stream().flatMap(path -> mentions.under(path).stream()).toList();

    // then
    assertThat(found).isEmpty();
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
