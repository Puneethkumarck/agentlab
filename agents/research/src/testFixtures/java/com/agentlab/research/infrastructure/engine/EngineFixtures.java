package com.agentlab.research.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.Step;
import com.agentlab.research.domain.report.FinalAnswer;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.List;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@NoArgsConstructor(access = PRIVATE)
public final class EngineFixtures {

  public static ResearchRunContext runWith(FinalAnswer answer) {
    var run = ResearchRunContext.start(RunId.random(), RunBudget.defaults(), event -> {});
    run.recordFinalAnswer(answer);
    return run;
  }

  public static ResearchRunContext startedRun() {
    return ResearchRunContext.start(RunId.random(), RunBudget.defaults(), event -> {});
  }

  public static ResearchRunContext stoppedRun() {
    var platform =
        RunContext.start(
            RunId.random(), new RunBudget(1, 60_000, Duration.ofMinutes(2)), FinalAnswerTool.NAME);
    platform.beforeModelCall();
    platform.afterModelCall(0, Step.of());
    platform.beforeModelCall();
    return new ResearchRunContext(platform);
  }

  public static Prompt promptFor(ResearchRunContext run, Message question) {
    return new Prompt(
        List.of(question),
        ToolCallingChatOptions.builder().toolContext(run.asToolContext()).build());
  }

  public static ChatClientRequest requestFor(ResearchRunContext run) {
    return ChatClientRequest.builder().prompt(promptFor(run, new UserMessage("question"))).build();
  }

  public static ToolResponse repaired(String problems) {
    return new ToolResponse(
        "call-2",
        FinalAnswerTool.NAME,
        RepairingToolCallingManager.error(problems, RepairingToolCallingManager.FIX));
  }
}
