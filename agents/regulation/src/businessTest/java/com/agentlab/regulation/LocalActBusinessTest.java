package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.LocalActFixtures.localFolder;
import static com.agentlab.regulation.test.fixtures.LocalActFixtures.putChimeInto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.NotPresentActResponse;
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
  void shouldHoldALocalActOnlyWhileItsFileIsPresent() throws IOException {
    // given
    var database = SharedPostgres.newDatabase();
    var file = putChimeInto(local);
    try (var agent = OtherVariant.startOn(database, "search", localFolder(local))) {
      assertThat(agent.acts().acts())
          .extracting(ActResponse::key, ActResponse::local)
          .containsExactly(tuple("lantern", false), tuple("chime", true));
      assertThat(agent.acts().notPresent()).isEmpty();
      assertThat(agent.searchFor("bell").results())
          .extracting(SearchResultResponse::jurisdiction)
          .contains("Chime Harbour");
    }
    Files.delete(file);

    // when
    try (var agent = OtherVariant.startOn(database, "search", localFolder(local))) {

      // then
      assertThat(agent.acts().acts()).extracting(ActResponse::key).containsExactly("lantern");
      assertThat(agent.acts().notPresent())
          .extracting(NotPresentActResponse::key)
          .containsExactly("chime");
      assertThat(agent.searchFor("bell").results())
          .extracting(SearchResultResponse::jurisdiction)
          .doesNotContain("Chime Harbour");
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
