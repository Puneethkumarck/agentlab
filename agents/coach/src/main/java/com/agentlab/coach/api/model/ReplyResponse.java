package com.agentlab.coach.api.model;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record ReplyResponse(String text, List<String> concepts, @Nullable String missingPart) {}
