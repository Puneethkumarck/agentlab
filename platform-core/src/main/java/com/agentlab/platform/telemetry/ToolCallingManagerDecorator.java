package com.agentlab.platform.telemetry;

import org.springframework.ai.model.tool.ToolCallingManager;

/**
 * An agent's own wrapper around the tool-calling manager, such as a repair of the model's final
 * answer. The platform applies every such bean inside its fencing and metering, in {@code @Order}
 * order with the first innermost, so metering always counts what the model receives.
 */
@FunctionalInterface
public interface ToolCallingManagerDecorator {

  ToolCallingManager decorate(ToolCallingManager manager);
}
