package com.agentlab.newsdesk.test.recording;

import static com.agentlab.platform.test.recording.RecordingFixtures.reply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SchemaReportTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '~',
      value = {
        "{\"stories\":[{\"category\":\"Regulation\",\"topics\":[\"STABLECOIN\",\"onchain_payments\"]}]}"
            + " | [Regulation, onchain_payments]",
        "{\"stories\":[{\"category\":\"REGULATION\",\"topics\":[\"STABLECOIN\"]}]} | []",
        "no JSON | []"
      })
  void shouldReportTokensAndEnumValuesInAnotherLetterCase(String text, String differing) {
    // given
    var reply = reply(endTurn(text));

    // when
    var report = SchemaReport.of(reply, 8192);

    // then
    assertThat(report)
        .isEqualTo(
            "stop reason end_turn, 20 of 8192 output tokens, cache read 0, cache write 0,"
                + " other letter case: "
                + differing);
  }
}
