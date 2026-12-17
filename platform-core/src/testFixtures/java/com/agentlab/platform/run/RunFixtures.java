package com.agentlab.platform.run;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class RunFixtures {

  public static final String GOAL = "final_answer";
  public static final Step SEARCH =
      Step.of(new ToolCallRequest("wiki_search", "{\"query\":\"a\"}"));
  public static final Step OTHER_SEARCH =
      Step.of(new ToolCallRequest("wiki_search", "{\"query\":\"b\"}"));
  public static final Step ANSWER = Step.of(new ToolCallRequest(GOAL, "{\"answer\":\"x\"}"));
}
