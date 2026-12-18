package com.agentlab.platform.test.model;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.concurrent.atomic.AtomicReference;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

@NoArgsConstructor(access = PRIVATE)
public final class FinalAnswerFixtures {

  public static final String ANSWER_HOLDER = "answer";

  public record Answer(String text, int source) {}

  public static class Tools {

    @Tool(name = "lookup", description = "Looks a value up.")
    public String lookup(String key) {
      return key + "=0.085";
    }

    @Tool(name = "final_answer", description = "Gives the final answer.", returnDirect = true)
    // the test always stores an AtomicReference<Answer> under this key
    @SuppressWarnings("unchecked")
    public String finalAnswer(Answer answer, ToolContext context) {
      ((AtomicReference<Answer>) context.getContext().get(ANSWER_HOLDER)).set(answer);
      return "recorded";
    }
  }
}
