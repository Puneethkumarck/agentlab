package com.agentlab.regulation.domain.corpus;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum ActFormat {
  CONSOLIDATED_EU_ACT("Art."),
  US_PUBLIC_LAW("§");

  private final String sign;

  public String pinpoint(String shortName, ProvisionAddress address) {
    return "%s %s %s".formatted(shortName, sign, address.place());
  }
}
