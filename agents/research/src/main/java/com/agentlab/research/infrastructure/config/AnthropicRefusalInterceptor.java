package com.agentlab.research.infrastructure.config;

import okhttp3.Interceptor;
import okhttp3.Response;
import okhttp3.ResponseBody;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;

final class AnthropicRefusalInterceptor implements Interceptor {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String REFUSAL = "refusal";

  @Override
  public Response intercept(Chain chain) throws IOException {
    var response = chain.proceed(chain.request());
    var type = response.body().contentType();
    if (response.code() != 200 || type == null || !"json".equals(type.subtype())) {
      return response;
    }
    var text = response.body().string();
    return response.newBuilder().body(ResponseBody.create(normalised(text), type)).build();
  }

  private static String normalised(String text) {
    if (!text.contains(REFUSAL)
        || !(JSON.readTree(text) instanceof ObjectNode message)
        || !REFUSAL.equals(message.path("stop_reason").asString())
        || !(message.get("content") instanceof ArrayNode content)
        || !content.isEmpty()) {
      return text;
    }
    content.addObject().put("type", "text").put("text", "");
    return JSON.writeValueAsString(message);
  }
}
