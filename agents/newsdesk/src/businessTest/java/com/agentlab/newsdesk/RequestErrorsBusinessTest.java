package com.agentlab.newsdesk;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class RequestErrorsBusinessTest extends BusinessTest {

  RequestErrorsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '~',
      value = {
        "{\"date\":\"2026-02-01\"} | 400 | AGL-NWS-0200",
        "{\"date\":\"2026-04-07\"} | 409 | AGL-NWS-0201",
        "{\"date\":\"2026-03-31\"} | 400 | AGL-NWS-0202",
        "{\"date\":\"2026-02-10\",\"variant\":\"chain\"} | 400 | AGL-NWS-0203",
        "{} | 400 | AGL-NWS-0003",
        "{\"date\":\"10 February\"} | 400 | AGL-NWS-0003"
      })
  void shouldRefuseTheRequestBeforeAnyModelCall(String request, int status, String code) {
    // when
    var reply = send(request);

    // then
    assertThat(reply.status()).isEqualTo(status);
    assertThat(reply.error().code()).isEqualTo(code);
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
