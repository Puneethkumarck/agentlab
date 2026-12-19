package com.agentlab.platform.test.wiremock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.StageRequest;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.jspecify.annotations.Nullable;

public final class StageReplies implements ResponseDefinitionTransformerV2 {

  static final String UNRECORDED = "X-Unrecorded-Request";

  private static final String NAME = "stage-replies";
  private static final int BAD_REQUEST = 400;
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final Map<Claim, AtomicInteger> claims = new ConcurrentHashMap<>();

  static ResponseDefinitionBuilder of(ModelRecording recording) {
    var replies = new HashMap<String, List<String>>();
    for (var index = 0; index < recording.requests().size(); index++) {
      var request = recording.requests().get(index);
      replies
          .computeIfAbsent(key(request.stage(), request.input()), key -> new ArrayList<>())
          .add(recording.bodies().get(index));
    }
    return error("This WireMock server was started without the extension " + NAME)
        .withTransformers(NAME)
        .withTransformerParameters(Map.copyOf(replies));
  }

  @Override
  public ResponseDefinition transform(ServeEvent event) {
    var stage = event.getRequest().getHeader(StageRequest.STAGE_HEADER);
    var input = event.getRequest().getHeader(StageRequest.INPUT_HEADER);
    var key = key(stage, input);
    var occurrence =
        claims
            .computeIfAbsent(
                new Claim(event.getStubMapping().getId(), key), claim -> new AtomicInteger())
            .incrementAndGet();
    var recorded = event.getTransformerParameters().get(key);
    if (recorded instanceof List<?> replies && occurrence <= replies.size()) {
      return okJson(String.valueOf(replies.get(occurrence - 1))).build();
    }
    return error(
            "No recorded reply for stage %s, input %s, occurrence %d"
                .formatted(stage, input, occurrence))
        .build();
  }

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public boolean applyGlobally() {
    return false;
  }

  private static String key(@Nullable String stage, @Nullable String input) {
    return stage + " " + input;
  }

  private static ResponseDefinitionBuilder error(String message) {
    return aResponse()
        .withStatus(BAD_REQUEST)
        .withHeader("Content-Type", "application/json")
        .withHeader(UNRECORDED, message)
        .withBody(
            JSON.writeValueAsString(
                Map.of(
                    "type",
                    "error",
                    "error",
                    Map.of("type", "invalid_request_error", "message", message))));
  }

  private record Claim(UUID stub, String key) {}
}
