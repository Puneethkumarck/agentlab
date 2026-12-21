package com.agentlab.newsdesk.test.model;

import com.agentlab.platform.advisor.ModelFallbackFixtures.TransientFailure;
import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.test.model.ScriptedChatModel;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@RequiredArgsConstructor
public final class RefusalThenOutageModel implements ChatModel, AuditLog {

  private static final int WAIT_SECONDS = 10;

  private final String plan;
  private final AtomicInteger calls = new AtomicInteger();
  private final CountDownLatch bothInFlight = new CountDownLatch(2);
  private final CountDownLatch workerAndRunStopped = new CountDownLatch(2);

  @Override
  public ChatResponse call(Prompt prompt) {
    var call = calls.incrementAndGet();
    if (call == 1) {
      return ScriptedChatModel.text(plan);
    }
    bothInFlight.countDown();
    if (call == 2) {
      await(bothInFlight);
      return ScriptedChatModel.refusal();
    }
    await(workerAndRunStopped);
    throw new TransientFailure();
  }

  @Override
  public void record(AuditEvent event) {
    if (event instanceof AuditEvent.RunStopped) {
      workerAndRunStopped.countDown();
    }
  }

  @Override
  public ChatOptions getOptions() {
    return ToolCallingChatOptions.builder().build();
  }

  @SneakyThrows(InterruptedException.class)
  private static void await(CountDownLatch latch) {
    if (!latch.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
      throw new IllegalStateException("The other worker did not get this far");
    }
  }
}
