package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_ISLANDS;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.CitedActResponse;
import com.agentlab.regulation.api.model.ClaimResponse;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.db.MigratedDatabase;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class JurisdictionUpgradeBusinessTest extends BusinessTest {

  private static final String FILL_THE_GAP = "--spring.flyway.out-of-order=true";

  private TestDatabase database;

  JurisdictionUpgradeBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void saveAnAnswerBeforeJurisdictions() {
    database = SharedPostgres.newDatabase();
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));
    OtherVariant.askOnce(database, "langgraph", QUESTION, "saved-before", null);
    MigratedDatabase.of(database).takeBackToBeforeJurisdictions();
  }

  @Test
  void shouldGiveAnAnswerSavedBeforeWithTheJurisdictionAndNoticeOfItsActs() {
    // when
    var response =
        OtherVariant.askOnce(database, "langgraph", QUESTION, "saved-before", null, FILL_THE_GAP);

    // then
    assertThat(response.answer().claims())
        .extracting(ClaimResponse::jurisdictions)
        .containsExactly(List.of("European Union"));
    assertThat(response.answer().acts())
        .extracting(CitedActResponse::notice)
        .singleElement()
        .asString()
        .contains("no legal effect");
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldStoreACorpusStoredBeforeAnewWithItsJurisdiction() {
    // when
    try (var agent = OtherVariant.startOn(database, "langgraph", FILL_THE_GAP)) {
      // then
      assertThat(agent.acts().acts())
          .extracting(ActResponse::jurisdiction)
          .containsExactly(LANTERN_ISLANDS);
    }
  }
}
