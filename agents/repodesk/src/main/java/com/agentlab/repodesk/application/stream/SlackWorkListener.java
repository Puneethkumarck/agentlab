package com.agentlab.repodesk.application.stream;

import com.agentlab.platform.slack.SlackListener;
import com.agentlab.repodesk.application.controller.ErrorCodes;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.WorkGate;

import com.google.gson.JsonElement;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.concurrent.ExecutorService;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackWorkListener implements SlackListener {

  private final SlackEventListener events;
  private final WorkGate gate;
  private final ExecutorService slackWork;

  private volatile List<Delivery> unfinished = List.of();

  @Override
  public void accept(JsonElement payload, Runnable acknowledge) {
    events.accept(payload, acknowledge);
  }

  @Override
  public String notConnectedCode() {
    return ErrorCodes.NOT_CONNECTED;
  }

  @Override
  public void starting() {
    unfinished = events.unfinished();
  }

  @Override
  public void connected() {
    events.pickUp(unfinished);
    unfinished = List.of();
  }

  @Override
  public void stopping() {
    gate.close();
  }

  @Override
  public void stopped() {
    slackWork.shutdownNow();
  }
}
