package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.regulation.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FinalAnswerTool {

  private static final String DESCRIPTION =
      "Gives the final answer and ends the run. Call it alone, after the other tools have returned"
          + " the whole text of every provision you cite. When the provisions do not answer some"
          + " part of the question, give only notFound. If it returns an error, fix what the error"
          + " names and call it again.";

  private final ToolMapper mapper;

  public ToolCallback callback() {
    return FinalAnswerCallback.of(DESCRIPTION, FinalAnswerArguments.class, this::record);
  }

  private void record(FinalAnswerArguments arguments, ToolContext context) {
    AnswerRunContext.from(context).record(mapper.toDomain(arguments));
  }
}
