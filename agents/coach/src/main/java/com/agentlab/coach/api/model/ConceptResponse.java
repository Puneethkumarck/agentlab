package com.agentlab.coach.api.model;

import java.util.List;

public record ConceptResponse(String id, String title, List<String> needs, String note) {}
