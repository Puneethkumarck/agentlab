package com.agentlab.regulation.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.answer.FinalAnswerErrors;
import com.agentlab.platform.tool.ToolErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class RegulationToolErrors {

  public static final ToolErrorCodes CODES = new ToolErrorCodes("REG");
  public static final String ACT_NOT_ALLOWED = CODES.code(109);
  public static final FinalAnswerErrors FINAL_ANSWER =
      new FinalAnswerErrors(
          CODES.code(108),
          "Read what is missing with read_provision if you need it, then call final_answer again"
              + " with the problems fixed. Cite only addresses whose whole text a tool result gave"
              + " you, or give only notFound.",
          "Call final_answer with claims that each cite the addresses they rest on, or with only"
              + " notFound naming the part the provisions do not answer.");
}
