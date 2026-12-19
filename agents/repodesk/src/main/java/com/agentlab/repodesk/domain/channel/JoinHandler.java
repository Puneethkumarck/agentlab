package com.agentlab.repodesk.domain.channel;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JoinHandler {

  private final SlackChannel channel;
  private final ReplyWriter writer;

  public void handle(String joined, String user) {
    if (user.equals(channel.agentId())) {
      channel.announce(joined, writer.introduce());
    }
  }
}
