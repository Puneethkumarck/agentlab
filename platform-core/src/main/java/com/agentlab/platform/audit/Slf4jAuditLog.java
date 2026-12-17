package com.agentlab.platform.audit;

import tools.jackson.databind.json.JsonMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Slf4jAuditLog implements AuditLog {

  public static final String LOGGER = "agentlab.audit";

  private static final Logger AUDIT = LoggerFactory.getLogger(LOGGER);
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Override
  public void record(AuditEvent event) {
    AUDIT.info("{}", JSON.writeValueAsString(event));
  }
}
