package com.agentlab.fixtures.architecture.javautillogging.domain;

import java.util.logging.Logger;

public class Logs {

  private static final Logger LOGGER = Logger.getLogger(Logs.class.getName());

  public void log(String text) {
    LOGGER.info(text);
  }
}
