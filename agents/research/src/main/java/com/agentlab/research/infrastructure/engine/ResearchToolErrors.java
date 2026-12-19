package com.agentlab.research.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.answer.FinalAnswerErrors;
import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.research.domain.research.ErrorPrefix;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ResearchToolErrors {

  public static final ToolErrorCodes CODES = new ToolErrorCodes(ErrorPrefix.RESEARCH);
  public static final String INVALID_FINAL_ANSWER = CODES.code(108);
  public static final FinalAnswerErrors FINAL_ANSWER =
      new FinalAnswerErrors(
          INVALID_FINAL_ANSWER,
          "Call final_answer again with the problems fixed: cite only source numbers that tool"
              + " results returned, or give only notAnswerable naming the part the sources cannot"
              + " answer.",
          "Call final_answer with the answer and the source numbers it rests on, or with only"
              + " notAnswerable naming the part the sources cannot answer.");
}
