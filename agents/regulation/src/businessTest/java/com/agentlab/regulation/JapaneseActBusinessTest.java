package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.act;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.article;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.caption;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.item;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.writeCorpus;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.api.model.CitationResponse;
import com.agentlab.regulation.api.model.CitedActResponse;
import com.agentlab.regulation.test.config.OtherVariant;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.web.server.LocalServerPort;

class JapaneseActBusinessTest extends BusinessTest {

  JapaneseActBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerFromAJapaneseActWithItsNoticeAndWhatItLacks(@TempDir Path folder) {
    // given
    writeCorpus(
        folder,
        act(caption("Lights"), article("1  A keeper lights:"), item("(i) the lamp at dusk.")));
    anthropic.stubConversation(
        read("toolu_1", "beacon:1(1)(i)"), claims("toolu_2", "beacon:1(1)(i)"));

    // when
    var response =
        OtherVariant.askOnce(
            SharedPostgres.newDatabase(),
            "graph",
            "What does a keeper light at dusk?",
            null,
            "beacon",
            "--regulation.corpus.directory=" + folder);

    // then
    assertThat(response.answer().claims())
        .singleElement()
        .satisfies(claim -> {
          assertThat(claim.jurisdictions()).containsExactly("Beacon Bay");
          assertThat(claim.citations())
              .containsExactly(
                  new CitationResponse(
                      "beacon:1(1)(i)", "Beacon Act Art. 1(1)(i)", "the lamp at dusk."));
        });
    assertThat(response.answer().acts())
        .singleElement()
        .returns("This is a reference translation.", CitedActResponse::notice)
        .returns(List.of("Act No. 9 of 2026"), CitedActResponse::missingAmendments);
  }
}
