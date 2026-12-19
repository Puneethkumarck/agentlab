package com.agentlab.repodesk.domain.channel;

public record Reaction(String channel, String message, String user, String emoji) {

  public static final String OFFER = "eyes";

  public boolean isOffer() {
    return OFFER.equals(emoji);
  }
}
