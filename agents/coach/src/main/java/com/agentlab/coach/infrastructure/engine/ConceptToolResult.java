package com.agentlab.coach.infrastructure.engine;

import java.util.List;

public record ConceptToolResult(String id, String title, List<String> needs, String note) {}
