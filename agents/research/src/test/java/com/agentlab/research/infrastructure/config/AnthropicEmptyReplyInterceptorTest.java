package com.agentlab.research.infrastructure.config;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.emptyReply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;

class AnthropicEmptyReplyInterceptorTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final MediaType APPLICATION_JSON = MediaType.get("application/json");

  private final AnthropicEmptyReplyInterceptor interceptor = new AnthropicEmptyReplyInterceptor();

  @Test
  void shouldGiveEmptyRefusalOneEmptyTextBlock() throws Exception {
    // given
    var chain = chain(200, refusal(), APPLICATION_JSON);

    // when
    var response = interceptor.intercept(chain);

    // then
    var body = JSON.readTree(response.body().string());
    assertThat(body.get("content")).isEqualTo(JSON.readTree("[{\"type\":\"text\",\"text\":\"\"}]"));
    assertThat(body.get("stop_reason").asString()).isEqualTo("refusal");
    assertThat(body.get("usage")).isEqualTo(JSON.readTree(refusal()).get("usage"));
  }

  @Test
  void shouldGiveEmptyEndTurnReplyOneEmptyTextBlock() throws Exception {
    // given
    var chain = chain(200, withUsage(emptyReply(), 70000, 0), APPLICATION_JSON);

    // when
    var response = interceptor.intercept(chain);

    // then
    var body = JSON.readTree(response.body().string());
    assertThat(body.get("content")).isEqualTo(JSON.readTree("[{\"type\":\"text\",\"text\":\"\"}]"));
    assertThat(body.get("stop_reason").asString()).isEqualTo("end_turn");
    assertThat(body.get("usage").get("input_tokens").asInt()).isEqualTo(70000);
  }

  @Test
  void shouldPassOtherReplyThroughUnchanged() throws Exception {
    // given
    var chain = chain(200, endTurn("done"), APPLICATION_JSON);

    // when
    var response = interceptor.intercept(chain);

    // then
    assertThat(JSON.readTree(response.body().string())).isEqualTo(JSON.readTree(endTurn("done")));
  }

  @Test
  void shouldLeaveErrorResponseUnread() throws Exception {
    // given
    var chain = chain(500, "{\"type\":\"error\"}", APPLICATION_JSON);

    // when
    var response = interceptor.intercept(chain);

    // then
    assertThat(response.code()).isEqualTo(500);
    assertThat(response.body().string()).isEqualTo("{\"type\":\"error\"}");
  }

  @Test
  void shouldLeaveStreamUnread() throws Exception {
    // given
    var stream = "event: message_start\ndata: {}\n\n";
    var chain = chain(200, stream, MediaType.get("text/event-stream"));

    // when
    var response = interceptor.intercept(chain);

    // then
    assertThat(response.body().string()).isEqualTo(stream);
  }

  private static Interceptor.Chain chain(int code, String body, MediaType type) throws Exception {
    var request = new Request.Builder().url("http://localhost/v1/messages").build();
    var response =
        new Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("status")
            .body(ResponseBody.create(body, type))
            .build();
    var chain = mock(Interceptor.Chain.class);
    given(chain.request()).willReturn(request);
    given(chain.proceed(request)).willReturn(response);
    return chain;
  }
}
