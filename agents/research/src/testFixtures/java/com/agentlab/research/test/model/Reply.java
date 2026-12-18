package com.agentlab.research.test.model;

import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.api.model.ResearchResponse;

import org.jspecify.annotations.Nullable;

public record Reply(int status, @Nullable ResearchResponse research, @Nullable ApiError error) {}
