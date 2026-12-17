package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.advisor.ModelReplies;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

@Slf4j
class FinalAnswerReminderAdvisor implements CallAdvisor {

  static final String NO_FINAL_ANSWER = "The reply ended without calling final_answer";
  static final String FIX =
      "Call final_answer with the answer and the source numbers it rests on, or with only"
          + " notAnswerable naming the part the sources cannot answer.";

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var response = chain.nextCall(request);
    var chatResponse = response.chatResponse();
    var run = ResearchRunContext.from(request.prompt()).orElse(null);
    if (chatResponse == null
        || chatResponse.hasToolCalls()
        || run == null
        || run.stopOutcome().isPresent()
        || run.finalAnswer().isPresent()
        || !run.startRepair()) {
      return response;
    }
    log.info("run {} reply ended without final_answer, repairing", run.id());
    var messages = new ArrayList<Message>(request.prompt().getInstructions());
    ModelReplies.output(chatResponse).ifPresent(messages::add);
    messages.add(new UserMessage(RepairingToolCallingManager.error(NO_FINAL_ANSWER, FIX)));
    var repair =
        request.mutate().prompt(request.prompt().mutate().messages(messages).build()).build();
    return chain.copy(this).nextCall(repair);
  }

  @Override
  public String getName() {
    return "final-answer-reminder";
  }

  @Override
  public int getOrder() {
    return ToolCallingAdvisor.DEFAULT_ORDER + 1;
  }
}
