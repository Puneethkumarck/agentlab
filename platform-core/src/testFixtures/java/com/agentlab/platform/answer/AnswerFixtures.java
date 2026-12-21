package com.agentlab.platform.answer;

import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunFixtures;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.Step;
import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.platform.tool.ToolErrorProcessor;

import io.micrometer.observation.ObservationRegistry;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerFixtures {

  public static final FinalAnswerErrors ERRORS =
      new FinalAnswerErrors("AGL-TST-0108", "Link only files you read.", "Call final_answer.");
  public static final Reply REPLY = new Reply("It is in Main.", "Main.java");
  public static final ToolResponse LOOKUP_RESPONSE =
      new ToolResponse("call-1", "read_file", "\"read\"");
  public static final ToolResponse FINAL_RESPONSE =
      new ToolResponse("call-2", FinalAnswerCallback.NAME, "Final answer recorded.");

  public record Reply(String text, String link) {}

  public record ReplyArguments(String text, String link) {}

  public record ReadArguments(String path) {}

  public record ReplyRun(Set<String> read, RunAnswer<Reply> answer) {

    private static final String KEY = "reply-run";

    public static ReplyRun start() {
      return of(RunFixtures.run());
    }

    public static ReplyRun stopped() {
      var run =
          RunContext.start(
              RunId.random(),
              new RunBudget(1, 60_000, Duration.ofMinutes(2)),
              FinalAnswerCallback.NAME);
      run.reserveStep();
      run.afterModelCall(0, Step.of());
      run.reserveStep();
      return of(run);
    }

    public static ReplyRun answered(Reply reply) {
      var run = start();
      run.answer().record(reply);
      return run;
    }

    public static ReplyRun answeredAfterRepair(Reply reply) {
      var run = start();
      run.answer().startRepair();
      run.answer().record(reply);
      return run;
    }

    private static ReplyRun of(RunContext run) {
      Set<String> read = ConcurrentHashMap.newKeySet();
      return new ReplyRun(
          read,
          new RunAnswer<>(
              run,
              reply ->
                  read.contains(reply.link()) ? List.of() : List.of("Not read: " + reply.link())));
    }

    static ReplyRun from(ToolContext context) {
      return (ReplyRun) context.getContext().get(KEY);
    }

    public Map<String, Object> asToolContext() {
      return Map.of(KEY, this, RunAnswer.KEY, answer);
    }

    public Prompt prompt(Message... messages) {
      return new Prompt(
          List.of(messages), ToolCallingChatOptions.builder().toolContext(asToolContext()).build());
    }

    public ChatClientRequest request() {
      return ChatClientRequest.builder().prompt(prompt(new UserMessage("question"))).build();
    }
  }

  public static ChatResponse finalAnswer(String link) {
    return toolCall("call-final", FinalAnswerCallback.NAME, replyJson(link));
  }

  public static String replyJson(String link) {
    return "{\"text\":\"It is in Main.\",\"link\":\"" + link + "\"}";
  }

  public static ToolResponse repaired(String... problems) {
    return new ToolResponse("call-2", FinalAnswerCallback.NAME, ERRORS.invalid(List.of(problems)));
  }

  public static void ask(ChatModel model, ReplyRun run) {
    ChatClient.builder(
            model,
            ObservationRegistry.NOOP,
            null,
            null,
            ToolCallingAdvisor.builder()
                .toolCallingManager(
                    new RepairingToolCallingManager(
                        ToolCallingManager.builder()
                            .toolExecutionExceptionProcessor(
                                new ToolErrorProcessor(new ToolErrorCodes("TST"), List.of()))
                            .build(),
                        ERRORS)))
        .build()
        .prompt("Where is the entry point?")
        .tools((Object[]) tools())
        .toolContext(run.asToolContext())
        .advisors(new FinalAnswerReminderAdvisor(new FinalAnswerReminder(ERRORS)))
        .call()
        .chatResponse();
  }

  public static List<ToolResponse> toolResults(ScriptedChatModel model, int call) {
    var last = model.prompts().get(call).getInstructions().getLast();
    return ((ToolResponseMessage) last).getResponses();
  }

  private static ToolCallback[] tools() {
    return new ToolCallback[] {
      FunctionToolCallback.<ReadArguments, String>builder(
              "read_file",
              (arguments, context) -> {
                ReplyRun.from(context).read().add(arguments.path());
                return "read";
              })
          .description("Reads a file")
          .inputType(ReadArguments.class)
          .build(),
      FinalAnswerCallback.of(
          "Gives the answer",
          ReplyArguments.class,
          (arguments, context) ->
              ReplyRun.from(context).answer().record(new Reply(arguments.text(), arguments.link())))
    };
  }
}
