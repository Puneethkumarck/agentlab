package com.agentlab.newsdesk.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.checkpoint.CheckpointKey;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@NoArgsConstructor(access = PRIVATE)
final class RequestKeys {

  static final String AGENT = "newsdesk";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  static CheckpointKey of(NewsDay day, Variant variant, String model, String promptVersions) {
    var request = JSON.writeValueAsBytes(new Request(day, variant.id()));
    return new CheckpointKey(AGENT, sha256(request), model + "," + promptVersions);
  }

  private static String sha256(byte[] content) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("Every Java platform has SHA-256", impossible);
    }
  }

  private record Request(NewsDay day, String variant) {}
}
