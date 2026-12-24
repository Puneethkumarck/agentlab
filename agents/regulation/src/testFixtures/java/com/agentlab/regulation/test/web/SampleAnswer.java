package com.agentlab.regulation.test.web;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.MESSAGES_PATH;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static lombok.AccessLevel.PRIVATE;

import com.github.tomakehurst.wiremock.WireMockServer;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class SampleAnswer {

  private static final String AFTER_A_LOOKUP = "\"tool_result\"";

  public static void toEveryQuestion(WireMockServer model) {
    model.stubFor(
        post(urlPathEqualTo(MESSAGES_PATH)).willReturn(okJson(read("toolu_1", "lantern:3"))));
    model.stubFor(
        post(urlPathEqualTo(MESSAGES_PATH))
            .withRequestBody(containing(AFTER_A_LOOKUP))
            .willReturn(okJson(claims("toolu_2", "lantern:3(1)(a)", "lantern:3(1)(b)"))));
  }
}
