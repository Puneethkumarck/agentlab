package com.agentlab.regulation.domain.exceptions;

public class ProvisionNotHeldException extends RuntimeException {

  private ProvisionNotHeldException(String message) {
    super(message);
  }

  public static ProvisionNotHeldException at(String address) {
    return new ProvisionNotHeldException("No provision has the address " + address);
  }
}
