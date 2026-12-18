package com.agentlab.research.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.tool.ToolErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ResearchToolErrors {

  public static final ToolErrorCodes CODES = new ToolErrorCodes("RES");
  public static final String INVALID_FINAL_ANSWER = CODES.code(108);
}
