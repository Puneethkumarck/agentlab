package com.agentlab.repodesk.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.answer.FinalAnswerErrors;
import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.repodesk.domain.answer.ErrorPrefix;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class RepodeskToolErrors {

  public static final ToolErrorCodes CODES = new ToolErrorCodes(ErrorPrefix.REPODESK);
  public static final String INVALID_FINAL_ANSWER = CODES.code(108);
  public static final String OUTSIDE_REPOSITORY = CODES.code(109);
  public static final String RATE_LIMITED = CODES.code(110);
  public static final FinalAnswerErrors FINAL_ANSWER =
      new FinalAnswerErrors(
          INVALID_FINAL_ANSWER,
          "Call final_answer again with the problems fixed, or with only notFound when the sources"
              + " do not hold the answer.",
          "Call final_answer with kind, plain, details and the source numbers, or with only notFound"
              + " when the sources do not hold the answer.");
}
