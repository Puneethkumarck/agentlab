package com.agentlab.platform.model;

import static lombok.AccessLevel.PRIVATE;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.InternalServerException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import lombok.NoArgsConstructor;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

@NoArgsConstructor(access = PRIVATE)
public final class ModelFixtures {

  public static InternalServerException anthropicServerError(int status) {
    return InternalServerException.builder()
        .statusCode(status)
        .headers(Headers.builder().build())
        .body(JsonValue.from(Map.of()))
        .build();
  }

  public static RateLimitException anthropicRateLimit() {
    return RateLimitException.builder()
        .headers(Headers.builder().build())
        .body(JsonValue.from(Map.of()))
        .build();
  }

  public static UnexpectedStatusCodeException anthropicUnexpected(int status) {
    return UnexpectedStatusCodeException.builder()
        .statusCode(status)
        .headers(Headers.builder().build())
        .body(JsonValue.from(Map.of()))
        .build();
  }

  public static BadRequestException anthropicBadRequest() {
    return BadRequestException.builder()
        .headers(Headers.builder().build())
        .body(JsonValue.from(Map.of()))
        .build();
  }

  public static HttpServerErrorException restServerError(HttpStatus status) {
    return HttpServerErrorException.create(
        status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
  }

  public static HttpClientErrorException restClientError(HttpStatus status) {
    return HttpClientErrorException.create(
        status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
  }

  public static Interceptor.Chain chain(int code, String body, MediaType type) throws Exception {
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
