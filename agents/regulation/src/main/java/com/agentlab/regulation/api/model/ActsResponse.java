package com.agentlab.regulation.api.model;

import java.util.List;

public record ActsResponse(
    List<ActResponse> acts, List<NotPresentActResponse> notPresent, String notice) {}
