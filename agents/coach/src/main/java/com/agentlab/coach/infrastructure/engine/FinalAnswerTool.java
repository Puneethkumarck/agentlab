package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.infrastructure.engine.mapper.ToolMapper;
import com.agentlab.platform.answer.FinalAnswerCallback;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FinalAnswerTool {

  private static final String DESCRIPTION =
      "Gives your reply to the learner and ends the run. Call it alone, after read_concept has"
          + " returned every concept the reply rests on. When the course covers nothing of"
          + " what the learner asks, give only notFound. If it returns an error, fix what the error names"
          + " and call it again.";

  private final ToolMapper mapper;

  public ToolCallback callback() {
    return FinalAnswerCallback.of(DESCRIPTION, FinalAnswerArguments.class, this::record);
  }

  private void record(FinalAnswerArguments arguments, ToolContext context) {
    TurnRunContext.from(context).record(mapper.toDomain(arguments));
  }
}
