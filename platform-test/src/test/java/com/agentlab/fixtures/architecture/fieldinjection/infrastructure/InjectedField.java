package com.agentlab.fixtures.architecture.fieldinjection.infrastructure;

import org.springframework.beans.factory.annotation.Autowired;

public class InjectedField {

  @Autowired private Object dependency;

  public Object dependency() {
    return dependency;
  }
}
