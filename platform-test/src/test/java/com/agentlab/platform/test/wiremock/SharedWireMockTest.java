package com.agentlab.platform.test.wiremock;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SharedWireMockTest {

  @Test
  void shouldListenOnTheLoopbackAddressOnly() {
    // when
    var address = SharedWireMock.server().getOptions().bindAddress();

    // then
    assertThat(address).isEqualTo("127.0.0.1");
  }

  @Test
  void shouldGiveTheAddressItListensOnAndNotAName() {
    // when
    var url = SharedWireMock.baseUrl();

    // then
    assertThat(url).isEqualTo("http://127.0.0.1:" + SharedWireMock.server().port());
  }
}
