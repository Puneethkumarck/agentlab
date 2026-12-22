package com.agentlab.regulation.api.model;

import java.util.List;

public record AnswerResponse(
    List<ClaimResponse> claims, List<CitedActResponse> acts, String notice) {}
