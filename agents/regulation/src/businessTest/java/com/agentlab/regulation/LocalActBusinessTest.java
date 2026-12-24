package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.LocalActFixtures.chimeHeld;
import static com.agentlab.regulation.test.fixtures.LocalActFixtures.localFolder;
import static com.agentlab.regulation.test.fixtures.LocalActFixtures.putChimeInto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.api.model.SearchResultResponse;
import com.agentlab.regulation.test.config.OtherVariant;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalActBusinessTest {

  @TempDir private Path local;

  @Test
  void shouldListALocalActWhoseFileIsPresent() {
    // given
    putChimeInto(local);
    var database = SharedPostgres.newDatabase();

    try (var agent = OtherVariant.startOn(database, "search", localFolder(local))) {
      // when
      var response = agent.acts();

      // then
      assertThat(response.acts()).last().isEqualTo(chimeHeld());
      assertThat(response.notPresent()).isEmpty();
    }
  }

  @Test
  void shouldFindTheProvisionsOfALocalActWhoseFileIsPresent() {
    // given
    putChimeInto(local);
    var database = SharedPostgres.newDatabase();

    try (var agent = OtherVariant.startOn(database, "search", localFolder(local))) {
      // when
      var response = agent.searchFor("bell");

      // then
      assertThat(response.results())
          .extracting(SearchResultResponse::address)
          .anyMatch(address -> address.startsWith("chime:"));
    }
  }

  @Test
  void shouldNoLongerHoldALocalActWhoseFileWasRemoved() throws IOException {
    // given
    var file = putChimeInto(local);
    var database = SharedPostgres.newDatabase();
    OtherVariant.startOn(database, "search", localFolder(local)).close();
    Files.delete(file);

    try (var agent = OtherVariant.startOn(database, "search", localFolder(local))) {
      // when
      var response = agent.searchFor("bell");

      // then
      assertThat(response.results())
          .extracting(SearchResultResponse::address)
          .isNotEmpty()
          .noneMatch(address -> address.startsWith("chime:"));
    }
  }

  @Test
  void shouldNotStartWithALocalFileThatDiffersFromItsManifest() throws IOException {
    // given
    var file = putChimeInto(local);
    Files.writeString(file, "another text");

    // when
    var thrown =
        catchThrowable(
            () -> OtherVariant.startOn(SharedPostgres.newDatabase(), "search", localFolder(local)));

    // then
    assertThat(thrown).hasStackTraceContaining(file.toString());
  }
}
