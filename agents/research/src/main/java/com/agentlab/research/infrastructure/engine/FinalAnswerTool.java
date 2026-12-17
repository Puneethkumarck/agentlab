package com.agentlab.research.infrastructure.engine;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class FinalAnswerTool {

  @Tool(
      name = "final_answer",
      returnDirect = true,
      description =
          "Gives the final answer and ends the research. Call it exactly once, after the other"
              + " tools have fetched every fact the answer needs, citing the source numbers they"
              + " returned.")
  public String finalAnswer(
      @ToolParam(description = "The research report") FinalAnswerArguments report,
      ToolContext context) {
    ResearchRun.from(context).recordFinalAnswer(report.toFinalAnswer());
    return "Final answer recorded.";
  }
}
