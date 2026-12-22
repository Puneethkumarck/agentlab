package com.agentlab.coach.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.answer.FinalAnswerErrors;
import com.agentlab.platform.tool.ToolErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class CoachToolErrors {

  public static final ToolErrorCodes CODES = new ToolErrorCodes("COA");
  public static final FinalAnswerErrors FINAL_ANSWER =
      new FinalAnswerErrors(
          CODES.code(108),
          "Read what is missing with read_concept if you need it, then call final_answer again with"
              + " the problems fixed. Name only concepts that you read before the answer or that an"
              + " earlier turn used, or give only notFound.",
          "Call final_answer with your reply and the concepts it used, or with only notFound naming"
              + " the part that the course does not cover.");
}
