package com.agentlab.platform.answer;

import com.agentlab.platform.advisor.ModelReplies;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

@Slf4j
@RequiredArgsConstructor
public class FinalAnswerReminder {

  private final FinalAnswerErrors errors;

  public Optional<List<Message>> remind(Prompt prompt, @Nullable ChatResponse reply) {
    if (reply == null || reply.hasToolCalls()) {
      return Optional.empty();
    }
    return RunAnswer.from(prompt)
        .filter(RunAnswer::awaited)
        .filter(RunAnswer::startRepair)
        .map(answer -> {
          log.info(
              "run {} reply ended without {}, repairing", answer.runId(), FinalAnswerCallback.NAME);
          var messages = new ArrayList<Message>(prompt.getInstructions());
          ModelReplies.output(reply).ifPresent(messages::add);
          messages.add(new UserMessage(errors.missing()));
          return messages;
        });
  }
}
