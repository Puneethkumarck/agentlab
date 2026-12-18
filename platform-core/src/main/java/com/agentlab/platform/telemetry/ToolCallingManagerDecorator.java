package com.agentlab.platform.telemetry;

import org.springframework.ai.model.tool.ToolCallingManager;

@FunctionalInterface
public interface ToolCallingManagerDecorator {

  ToolCallingManager decorate(ToolCallingManager manager);
}
