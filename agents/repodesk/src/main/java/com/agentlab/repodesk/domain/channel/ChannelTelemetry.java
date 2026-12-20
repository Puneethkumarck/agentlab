package com.agentlab.repodesk.domain.channel;

public interface ChannelTelemetry {

  void answered(MessageRef message, String reply);

  void picture(boolean posted);
}
