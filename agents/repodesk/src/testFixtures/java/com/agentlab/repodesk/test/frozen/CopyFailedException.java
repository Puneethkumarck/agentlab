package com.agentlab.repodesk.test.frozen;

public class CopyFailedException extends RuntimeException {

  CopyFailedException(String message) {
    super(message);
  }

  CopyFailedException(String message, Throwable cause) {
    super(message, cause);
  }
}
