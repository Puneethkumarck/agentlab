package com.agentlab.newsdesk.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

@JsonPropertyOrder({"changes", "score"})
public record ReviewReply(List<String> changes, int score) {}
