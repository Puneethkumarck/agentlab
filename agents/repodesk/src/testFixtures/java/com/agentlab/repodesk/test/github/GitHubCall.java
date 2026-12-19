package com.agentlab.repodesk.test.github;

import java.util.Map;

public record GitHubCall(String tool, Map<String, Object> arguments) {}
