package com.agentlab.platform.stage;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import org.springframework.ai.chat.messages.Message;

@NoArgsConstructor(access = PRIVATE)
final class CheckpointInput {

  static String of(StageInput input, List<Message> messages) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      for (var message : messages) {
        digest.update(message.getMessageType().getValue().getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
        digest.update(String.valueOf(message.getText()).getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
      }
      return input + " sha256=" + HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("Every Java platform has SHA-256", impossible);
    }
  }
}
