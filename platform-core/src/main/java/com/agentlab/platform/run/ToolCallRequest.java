package com.agentlab.platform.run;

/** One tool call a model reply asks for: the tool's name and its arguments as sent. */
public record ToolCallRequest(String name, String arguments) {}
