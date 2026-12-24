package com.agentlab.regulation.infrastructure.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.infrastructure.db.run.OutcomeJson;
import com.agentlab.regulation.test.db.MigratedDatabase;

import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JurisdictionMigrationIntegrationTest {

  private static final String ANSWERED_BEFORE =
      """
      {"kind": "answered", "runId": {"value": "0199f0a4-0000-7000-8000-000000000382"}, "claims": [], "acts": [
        {"key": "genius", "shortName": "GENIUS Act", "title": "Public Law", "identifier": "119-27",
         "version": "2025-07-18", "origin": "https://example.org/genius", "licence": "None",
         "format": "US_PUBLIC_LAW"},
        {"key": "mica", "shortName": "MiCA", "title": "Regulation", "identifier": "2023/1114",
         "version": "2024-01-09", "origin": "https://example.org/mica", "licence": "CC BY 4.0",
         "format": "CONSOLIDATED_EU_ACT"}]}
      """;

  private static final JsonMapper JSON = new JsonMapper();

  private final MigratedDatabase database = MigratedDatabase.at("9");

  @Test
  void shouldGiveTheActsOfAnAnswerSavedBeforeTheirJurisdictionAndNotice() {
    // given
    database.saveOutcome("before", ANSWERED_BEFORE);

    // when
    database.migrateTo("latest");

    // then
    assertThat(((AnswerRun.Answered) OutcomeJson.read(database.outcomeOf("before"))).acts())
        .satisfiesExactly(
            genius -> {
              assertThat(genius.jurisdiction()).isEqualTo("United States");
              assertThat(genius.notice()).contains("as enacted, without later amendments");
              assertThat(genius.missingAmendments()).isEmpty();
            },
            mica -> {
              assertThat(mica.jurisdiction()).isEqualTo("European Union");
              assertThat(mica.notice()).contains("no legal effect", "authentic");
              assertThat(mica.missingAmendments()).isEmpty();
            });
  }

  @ParameterizedTest
  @ValueSource(strings = {"a NUL \\u0000 here", "its escape \\\\u0000 here", "ein Schlüssel – 鍵"})
  void shouldKeepTheTextOfAnAnswerSavedBeforeToTheLetter(String text) {
    // given
    var before =
        ANSWERED_BEFORE.replace(
            "\"claims\": []", "\"claims\": [{\"text\": \"" + text + "\", \"citations\": []}]");
    database.saveOutcome("before", before);

    // when
    database.migrateTo("latest");

    // then
    var after = database.outcomeOf("before");
    assertThat(JSON.readTree(after).get("claims")).isEqualTo(JSON.readTree(before).get("claims"));
    assertThat(((AnswerRun.Answered) OutcomeJson.read(after)).acts())
        .extracting(ActDetails::jurisdiction)
        .containsExactly("United States", "European Union");
  }

  @Test
  void shouldLeaveEveryOtherOutcomeAsItIs() {
    // given
    var stopped = "{\"kind\":\"stopped\",\"outcome\":\"TIMEOUT\"}";
    database.saveOutcome("stopped", stopped);
    database.saveOutcome("unreadable", "{half");

    // when
    database.migrateTo("latest");

    // then
    assertThat(database.outcomeOf("stopped")).isEqualTo(stopped);
    assertThat(database.outcomeOf("unreadable")).isEqualTo("{half");
  }

  @Test
  void shouldNameTheJurisdictionOfAnActStoredBefore() {
    // given
    database.storeAUsAct("genius");

    // when
    database.migrateTo("latest");

    // then
    assertThat(database.jurisdictionOf("genius")).isEqualTo("United States");
  }
}
