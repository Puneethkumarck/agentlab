package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.act;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.article;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.caption;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.item;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.paragraph;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.writeCorpus;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.follow;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lookUp;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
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

  @Test
  void shouldCiteWhatAReferenceByPositionAndADefinedTermLeadTo(@TempDir Path folder) {
    // given
    writeCorpus(
        folder,
        act(
            article("1  The term \"signal lamp\" as used in this Act means a lamp seen at sea."),
            article("2  (1) A keeper lights a signal lamp at dusk."),
            paragraph("(2) The duty under the preceding paragraph ends as Cabinet Order says.")));
    anthropic.stubConversation(
        lookUp("toolu_1", "signal lamps"),
        follow("toolu_2", "beacon:2(2)", "out"),
        claims("toolu_3", "beacon:1(1)", "beacon:2(1)"));

    // when
    var response =
        OtherVariant.askOnce(
            SharedPostgres.newDatabase(),
            "graph",
            "Which lamp does a keeper light?",
            null,
            "beacon",
            "--regulation.corpus.directory=" + folder);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(response.answer().claims())
        .singleElement()
        .satisfies(claim ->
            assertThat(claim.citations())
                .extracting(CitationResponse::address)
                .containsExactly("beacon:1(1)", "beacon:2(1)"));
  }
}
