package com.agentlab.platform.test.recording;

import java.util.Objects;

public record StageRequest(String stage, String input) {

  public static final String STAGE_HEADER = "X-Stage";
  public static final String INPUT_HEADER = "X-Stage-Input";

  public StageRequest {
    Objects.requireNonNull(stage, "stage");
    Objects.requireNonNull(input, "input");
  }
}
