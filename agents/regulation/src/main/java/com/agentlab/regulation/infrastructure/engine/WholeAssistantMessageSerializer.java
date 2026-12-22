package com.agentlab.regulation.infrastructure.engine;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.serializer.std.NullableObjectSerializer;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.part.MessagePart;

final class WholeAssistantMessageSerializer implements NullableObjectSerializer<AssistantMessage> {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final TypeReference<List<MessagePart>> PARTS = new TypeReference<>() {};

  @Override
  public void write(AssistantMessage message, ObjectOutput out) throws IOException {
    out.writeObject(JSON.writerFor(PARTS).writeValueAsString(message.getParts()));
    out.writeObject(new HashMap<>(message.getMetadata()));
  }

  @Override
  public AssistantMessage read(ObjectInput in) throws IOException, ClassNotFoundException {
    var parts = JSON.readValue((String) in.readObject(), PARTS);
    var metadata = new HashMap<String, Object>();
    ((Map<?, ?>) in.readObject()).forEach((name, value) -> metadata.put((String) name, value));
    return AssistantMessage.builder().parts(parts).properties(metadata).build();
  }
}
