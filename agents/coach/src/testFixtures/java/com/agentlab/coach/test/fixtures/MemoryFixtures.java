package com.agentlab.coach.test.fixtures;

import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.api.model.TurnResponse.RefusedMemoryResponse;
import com.agentlab.coach.api.model.TurnResponse.RememberedResponse;
import com.agentlab.coach.domain.memory.CurrentMemories;
import com.agentlab.coach.domain.memory.Memory;
import com.agentlab.coach.domain.memory.MemoryKind;
import com.agentlab.coach.domain.memory.NewMemory;
import com.agentlab.coach.domain.memory.Proposal;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class MemoryFixtures {

  public static final String EVENINGS_SAID = "I can only study in the evenings.";
  public static final String EVENINGS = "Studies in the evenings";
  public static final String MORNINGS_SAID = "My evenings are gone, I have the mornings now.";
  public static final String MORNINGS = "Studies in the mornings";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static Memory memory(int number, String statement) {
    return Memory.builder()
        .id(new UUID(2, number))
        .learner(ADA)
        .kind(MemoryKind.FACT)
        .statement(statement)
        .quote("Quote " + number)
        .session(new UUID(0, 1))
        .turn(number)
        .rememberedAt(MONDAY)
        .build();
  }

  public static CurrentMemories memories(int count) {
    return new CurrentMemories(
        IntStream.rangeClosed(1, count)
            .mapToObj(number -> memory(number, "Statement " + number))
            .toList());
  }

  public static Proposal fact(String statement, String quote) {
    return new Proposal(MemoryKind.FACT, statement, quote, null);
  }

  public static NewMemory newFact(String statement, String quote, @Nullable UUID replaces) {
    return new NewMemory(UUID.randomUUID(), MemoryKind.FACT, statement, quote, replaces);
  }

  public static Map<String, String> proposed(String kind, String statement, String quote) {
    var fields = new LinkedHashMap<String, String>();
    fields.put("kind", kind);
    fields.put("statement", statement);
    fields.put("quote", quote);
    return fields;
  }

  public static Map<String, String> replacing(String memory, Map<String, String> proposal) {
    var fields = new LinkedHashMap<>(proposal);
    fields.put("replaces", memory);
    return fields;
  }

  @SafeVarargs
  public static String proposing(String id, String text, Map<String, String>... memories) {
    var arguments = new LinkedHashMap<String, Object>();
    arguments.put("reply", text);
    arguments.put("concepts", List.of());
    arguments.put("memories", List.of(memories));
    return ReplyFixtures.finalAnswer(id, JSON.writeValueAsString(arguments));
  }

  public static String checked(String... verdicts) {
    var given =
        IntStream.range(0, verdicts.length)
            .mapToObj(index -> Map.of("proposal", index + 1, "verdict", verdicts[index]))
            .toList();
    return endTurn(JSON.writeValueAsString(Map.of("verdicts", given)));
  }

  public static TurnResponse remembering(TurnResponse turn, RememberedResponse... remembered) {
    return turn.toBuilder().remembered(List.of(remembered)).build();
  }

  public static TurnResponse refusing(TurnResponse turn, RefusedMemoryResponse... refused) {
    return turn.toBuilder().refused(List.of(refused)).build();
  }
}
