package com.agentlab.repodesk.test.github;

class UnknownQualifierException extends RuntimeException {

  UnknownQualifierException(String name) {
    super("the stand-in does not know the search qualifier \"" + name + "\"");
  }
}
