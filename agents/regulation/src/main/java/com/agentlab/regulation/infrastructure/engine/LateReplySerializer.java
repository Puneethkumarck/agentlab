package com.agentlab.regulation.infrastructure.engine;

import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;

import org.bsc.langgraph4j.serializer.std.NullableObjectSerializer;

@RequiredArgsConstructor
final class LateReplySerializer implements NullableObjectSerializer<LateReply> {

  private final WholeAssistantMessageSerializer messages;

  @Override
  public void write(LateReply reply, ObjectOutput out) throws IOException {
    messages.write(reply.message(), out);
    out.writeUTF(reply.finishReason());
    out.writeInt(reply.tokens());
  }

  @Override
  public LateReply read(ObjectInput in) throws IOException, ClassNotFoundException {
    return new LateReply(messages.read(in), in.readUTF(), in.readInt());
  }
}
