package com.agentlab.newsdesk.test.model;

import com.agentlab.newsdesk.api.model.ApiError;
import com.agentlab.newsdesk.api.model.DigestRunResponse;

import org.jspecify.annotations.Nullable;

public record Reply(int status, @Nullable DigestRunResponse run, @Nullable ApiError error) {}
