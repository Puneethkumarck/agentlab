package com.agentlab.platform.advisor;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunContext;

import io.micrometer.observation.ObservationRegistry;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.metadata.ToolMetadata;

@NoArgsConstructor(access = PRIVATE)
public final class ChatClientFixtures {

  public static ChatClient client(ChatModel model) {
    return ChatClient.builder(
            model,
            ObservationRegistry.NOOP,
            null,
            null,
            ToolCallingAdvisor.builder().toolCallingManager(ToolCallingManager.builder().build()))
        .build();
  }

  public static ToolCallback tool(String name) {
    return tool(name, false, input -> {});
  }

  public static ToolCallback tool(
      String name, boolean returnDirect, Consumer<Map<String, Object>> onCall) {
    return FunctionToolCallback.<Map<String, Object>, String>builder(
            name,
            (input, context) -> {
              onCall.accept(input);
              return "ok";
            })
        .inputType(Map.class)
        .toolMetadata(ToolMetadata.builder().returnDirect(returnDirect).build())
        .build();
  }

  public static ChatResponse ask(
      ChatModel model,
      RunContext run,
      List<ToolCallback> tools,
      Map<String, Object> params,
      Advisor... advisors) {
    return ask(model, ToolCallingChatOptions.builder(), run, tools, params, advisors);
  }

  public static ChatResponse ask(
      ChatModel model,
      ChatOptions.Builder<?> options,
      RunContext run,
      List<ToolCallback> tools,
      Map<String, Object> params,
      Advisor... advisors) {
    return client(model)
        .prompt()
        .user("question")
        .options(options)
        .tools((Object[]) tools.toArray(ToolCallback[]::new))
        .toolContext(Map.of(RunContext.KEY, run))
        .advisors(spec -> spec.advisors(advisors).params(params))
        .call()
        .chatResponse();
  }
}
