package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.repodesk.infrastructure.engine.mapper.FinalAnswerMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FinalAnswerTool {

  private static final String DESCRIPTION =
      "Gives the final answer and ends the run. Call it after the other tools have read what the"
          + " answer rests on, with their source numbers. When the sources do not hold the answer,"
          + " give only notFound. If it returns an error, fix what the error names and call it"
          + " again.";

  private final FinalAnswerMapper mapper;

  public ToolCallback callback() {
    return FinalAnswerCallback.of(DESCRIPTION, FinalAnswerArguments.class, this::record);
  }

  private void record(FinalAnswerArguments arguments, ToolContext context) {
    AnswerRunContext.from(context).finalAnswer().record(mapper.toDomain(arguments));
  }
}
