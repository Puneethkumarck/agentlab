package com.agentlab.repodesk.domain.channel;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JoinHandler {

  private final SlackChannel channel;
  private final ReplyWriter writer;
  private final @Nullable Screener screener;

  public void handle(String joined, String user) {
    if (user.equals(channel.agentId())) {
      channel.announce(
          joined, screener == null ? writer.introduceForMentions() : writer.introduce());
    }
  }
}
