package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.research.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FinalAnswerTool {

  private static final String DESCRIPTION =
      "Gives the final answer and ends the research. Call it after the other tools have fetched"
          + " every fact the answer needs, citing the source numbers they returned. When any part"
          + " of the question cannot be answered from tool results, give only notAnswerable naming"
          + " that part. If it returns an error, fix what the error names and call it again.";

  private final ToolMapper mapper;

  public ToolCallback callback() {
    return FinalAnswerCallback.of(DESCRIPTION, FinalAnswerArguments.class, this::record);
  }

  private void record(FinalAnswerArguments arguments, ToolContext context) {
    ResearchRunContext.from(context).finalAnswer().record(mapper.toDomain(arguments));
  }
}
