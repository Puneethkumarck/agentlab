package com.agentlab.repodesk.test.github;

class UnknownQualifierException extends RuntimeException {

  UnknownQualifierException(String name) {
    super("failed to search: \"" + name + "\" is not supported");
  }
}
