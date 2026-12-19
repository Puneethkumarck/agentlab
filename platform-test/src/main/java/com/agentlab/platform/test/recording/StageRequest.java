package com.agentlab.platform.test.recording;

public record StageRequest(String stage, String input) {

  public static final String STAGE_HEADER = "X-Stage";
  public static final String INPUT_HEADER = "X-Stage-Input";
}
