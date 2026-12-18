package com.agentlab.platform.tool;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

@NoArgsConstructor(access = PRIVATE)
public final class AgentTools {

  public static ToolCallback[] from(Object... sources) {
    var tools =
        Arrays.stream(sources)
            .flatMap(source ->
                source instanceof ToolCallback callback
                    ? Arrays.stream(new ToolCallback[] {callback})
                    : Arrays.stream(ToolCallbacks.from(source)))
            .sorted(Comparator.comparing(tool -> tool.getToolDefinition().name()))
            .toArray(ToolCallback[]::new);
    var names = new HashSet<String>();
    for (var tool : tools) {
      var name = tool.getToolDefinition().name();
      if (!names.add(name)) {
        throw new IllegalArgumentException("Two tools are named " + name);
      }
    }
    return tools;
  }
}
